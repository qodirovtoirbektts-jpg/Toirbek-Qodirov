package com.example.data.ai

import android.util.Log
import com.example.domain.bst.BstEngine
import com.example.domain.bst.BstNode
import com.example.domain.bst.TraversalOrder
import com.example.domain.quest.QuestDefinition
import com.example.domain.quest.QuestMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TreasureGuardianAi"
// Prioritize ultra-fast flash-lite (MINIMAL thinking) for near-instant interactive responses,
// with gemini-4-hydrogen (LOW thinking) as automatic failover.
private const val FAST_PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val FAILOVER_MODEL = "gemini-4-hydrogen"
private const val PRIMARY_TIMEOUT_MS = 12_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiExplanationState {
    data object Idle : AiExplanationState
    data object Loading : AiExplanationState
    data class Streaming(val text: String) : AiExplanationState
    data class Success(val text: String) : AiExplanationState
    data class Error(val message: String) : AiExplanationState
}

class TreasureGuardianAi {

    private val guardianSystemInstruction = content {
        text(
            "Sen 'Xazina Labirinti' o‘yinidagi tajribali algoritm ustozisan. " +
                "O‘zbek tilida qisqa, jonli va aniq javob ber (iloji bo‘lsa 1-bosqich, 2-bosqich shaklida tushuntir, 3–5 jumladan oshmasin). " +
                "Faqat so‘rovda berilgan haqiqiy daraxt tugunlari va tartiblariga tayan, o‘zingdan son qo‘shma."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 768
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = guardianSystemInstruction
        )

    private val primaryTextModel by lazy {
        createTextModel(FAST_PRIMARY_MODEL, ThinkingLevel.MINIMAL)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FAILOVER_MODEL, ThinkingLevel.LOW)
    }

    private val questSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "O'zbek tilida qisqa sarguzasht topshiriq nomi"),
            "story" to Schema.string(description = "O'zbek tilida 1-2 jumlali topshiriq hikoyasi"),
            "values" to Schema.array(
                items = Schema.integer(),
                description = "BST qurish uchun 7 dan 11 tagacha takrorlanmas butun sonlar (10 dan 99 gacha)"
            ),
            "mode" to Schema.enumeration(
                values = listOf("SEARCH", "INSERT", "INORDER", "PREORDER", "POSTORDER"),
                description = "Topshiriq turi"
            ),
            "targetValue" to Schema.integer(description = "SEARCH uchun values ichidagi son, INSERT uchun values da yo'q son"),
            "hint" to Schema.string(description = "O'zbek tilida qisqa maslahat")
        )
    )

    private fun createQuestModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = questSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = guardianSystemInstruction
        )

    private val primaryQuestModel by lazy {
        createQuestModel(FAST_PRIMARY_MODEL, ThinkingLevel.MINIMAL)
    }

    private val fallbackQuestModel by lazy {
        createQuestModel(FAILOVER_MODEL, ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fast primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Fast primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamTreeExplanation(
        root: BstNode?,
        userQuestion: String,
        recentTrace: List<String>
    ): Flow<AiExplanationState> = flow {
        emit(AiExplanationState.Loading)

        val analytics = BstEngine.analyze(root)

        val groundedPrompt = buildString {
            appendLine("Joriy BST xaritasi:")
            appendLine("- Ildiz: ${root?.value ?: "Bo'sh"}, Tugunlar: ${analytics.nodeCount}, Balandlik: ${analytics.height}, Muvozanat: ${if (analytics.isBalanced) "Ha" else "Yo'q"}")
            appendLine("- Inorder: ${analytics.inorder.take(20)}")
            appendLine("- Preorder: ${analytics.preorder.take(20)}")
            appendLine("- Postorder: ${analytics.postorder.take(20)}")
            if (recentTrace.isNotEmpty()) {
                appendLine("- Oxirgi qadamlar: ${recentTrace.takeLast(5).joinToString(" | ")}")
            }
            appendLine("Savol: $userQuestion")
        }

        try {
            val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(groundedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(AiExplanationState.Streaming(buffer.toString()))
                    }
                }
                buffer.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiExplanationState.Success(fullText.trim()))
            } else {
                emit(AiExplanationState.Error("Ustozdan javob olinmadi. Qayta urinib ko‘ring."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Explanation timed out after fallback", e)
            emit(AiExplanationState.Error("Ulanish vaqti tugadi. Internetni tekshirib qayta bosing."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stream explanation", e)
            emit(
                AiExplanationState.Error(
                    e.localizedMessage ?: "Ustoz bilan bog‘lanishda xatolik yuz berdi."
                )
            )
        }
    }

    suspend fun generateAiQuest(preferredMode: QuestMode? = null): Result<QuestDefinition> {
        val modeHint = preferredMode?.name ?: "SEARCH, INSERT, INORDER, PREORDER yoki POSTORDER"
        val prompt = """
            'Xazina Labirinti' o'yini uchun yangi BST topshirig'i tuz.
            Turi: $modeHint.
            Talablar:
            - values ro'yxatida 7..9 ta takrorlanmas son (10..99).
            - SEARCH bo'lsa targetValue values ichidan (ildizdan boshqa) olinsin.
            - INSERT bo'lsa targetValue values da yo'q 10..99 son bo'lsin.
            - Traversal bo'lsa targetValue birinchi son bo'lsin.
            - Matnlar o'zbek tilida, tabiiy o'yin uslubida bo'lsin.
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(primaryQuestModel, fallbackQuestModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Bo‘sh topshiriq qaytdi."))
            }

            val json = JSONObject(jsonString)
            val title = json.optString("title", "Yangi Xazina Topshirig‘i").trim().ifEmpty { "Yangi Xazina Topshirig‘i" }
            val story = json.optString("story", "Orollar orasidan to‘g‘ri yo‘lni toping!").trim()
            val mode = QuestMode.fromRaw(json.optString("mode", "SEARCH"))
            val rawValuesArray = json.optJSONArray("values")
            val parsedValues = buildList {
                if (rawValuesArray != null) {
                    for (i in 0 until rawValuesArray.length()) {
                        add(rawValuesArray.optInt(i))
                    }
                }
            }.distinct().filter { it in 1..999 }.take(12)

            val safeValues = if (parsedValues.size >= 5) parsedValues else listOf(52, 24, 76, 12, 38, 65, 88)
            var targetValue = json.optInt("targetValue", safeValues.last())

            when (mode) {
                QuestMode.SEARCH -> {
                    if (targetValue !in safeValues || targetValue == safeValues.first()) {
                        targetValue = safeValues.last()
                    }
                }
                QuestMode.INSERT -> {
                    if (targetValue in safeValues || targetValue !in 1..999) {
                        var candidate = (safeValues.min() + safeValues.max()) / 2
                        while (candidate in safeValues && candidate < 999) {
                            candidate++
                        }
                        targetValue = candidate
                    }
                }
                QuestMode.INORDER, QuestMode.PREORDER, QuestMode.POSTORDER -> {
                    targetValue = safeValues.first()
                }
            }

            val hint = json.optString("hint", "Chapga — kichik, o‘ngga — katta!").trim()
            val questId = "custom_${System.currentTimeMillis()}"

            Result.success(
                QuestDefinition(
                    id = questId,
                    title = title.take(70),
                    story = story,
                    difficultyLabel = "Maxsus Topshiriq",
                    mode = mode,
                    initialValues = safeValues,
                    targetValue = targetValue,
                    hint = hint,
                    xpReward = 220,
                    isAiGenerated = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quest generation timed out", e)
            Result.failure(IllegalStateException("Topshiriq yaratish vaqti tugadi. Qayta urinib ko‘ring.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate quest", e)
            Result.failure(e)
        }
    }
}
