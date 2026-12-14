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
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
            "Sen 'Xazina Labirinti' ilovasidagi dono Binar Qidiruv Daraxti (BST) ustozisan. " +
                "Foydalanuvchiga o‘zbek tilida, sarguzashtli, aniq va tushunarli tilda (3–5 jumlada) yordam ber. " +
                "Har doim so‘rovda berilgan haqiqiy daraxt sonlari va traversallarga tayangan holda javob ber, sonlarni o‘zingdan o‘ylab topma."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = guardianSystemInstruction
        )

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val questSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "O'zbek tilida qisqa sarguzasht kvest nomi"),
            "story" to Schema.string(description = "O'zbek tilida 1-2 jumlali kvest hikoyasi"),
            "values" to Schema.array(
                items = Schema.integer(),
                description = "BST qurish uchun 5 dan 9 tagacha takrorlanmas butun sonlar (10 dan 99 gacha)"
            ),
            "mode" to Schema.enumeration(
                values = listOf("SEARCH", "INSERT", "INORDER", "PREORDER", "POSTORDER"),
                description = "Kvest turi"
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
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = guardianSystemInstruction
        )

    private val primaryQuestModel by lazy {
        createQuestModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackQuestModel by lazy {
        createQuestModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamTreeExplanation(
        root: BstNode?,
        userQuestion: String,
        recentTrace: List<String>
    ): Flow<AiExplanationState> = flow {
        emit(AiExplanationState.Loading)

        val inorder = BstEngine.traverse(root, TraversalOrder.INORDER).visitedOrder
        val preorder = BstEngine.traverse(root, TraversalOrder.PREORDER).visitedOrder
        val postorder = BstEngine.traverse(root, TraversalOrder.POSTORDER).visitedOrder

        val groundedPrompt = buildString {
            appendLine("Joriy BST xaritasi haqiqiy ma'lumotlari:")
            appendLine("- Ildiz (Root): ${root?.value ?: "Bo'sh"}")
            appendLine("- Orollar soni: ${BstEngine.countNodes(root)}, Balandlik: ${BstEngine.height(root)}")
            appendLine("- Inorder (Chap->Ildiz->O'ng): $inorder")
            appendLine("- Preorder (Ildiz->Chap->O'ng): $preorder")
            appendLine("- Postorder (Chap->O'ng->Ildiz): $postorder")
            if (recentTrace.isNotEmpty()) {
                appendLine("- Oxirgi harakat qadamlari: ${recentTrace.takeLast(6).joinToString(" | ")}")
            }
            appendLine()
            appendLine("Foydalanuvchi savoli: $userQuestion")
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
                emit(AiExplanationState.Error("AI Qo‘riqchi bo‘sh javob qaytardi. Qayta urinib ko‘ring."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Explanation timed out after fallback", e)
            emit(AiExplanationState.Error("So‘rov vaqti tugadi. Iltimos, qayta urinib ko‘ring."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stream AI explanation", e)
            emit(
                AiExplanationState.Error(
                    e.localizedMessage ?: "AI Qo‘riqchi bilan bog‘lanishda xatolik yuz berdi."
                )
            )
        }
    }

    suspend fun generateAiQuest(preferredMode: QuestMode? = null): Result<QuestDefinition> {
        val modeHint = preferredMode?.name ?: "istalgan (SEARCH, INSERT, INORDER, PREORDER yoki POSTORDER)"
        val prompt = """
            'Xazina Labirinti' o'yini uchun yangi, qiziqarli Binar Qidiruv Daraxti (BST) kvesti yarat.
            Kvest turi: $modeHint.
            Talablar:
            - values ro'yxatida 6 yoki 7 ta takrorlanmas butun son bo'lsin (10..99).
            - Agar mode SEARCH bo'lsa, targetValue albatta values ichidan tanlansin (ildizdan boshqa son).
            - Agar mode INSERT bo'lsa, targetValue values ichida bo'lmagan 10..99 oraliqdagi son bo'lsin.
            - Agar mode INORDER, PREORDER yoki POSTORDER bo'lsa, targetValue birinchi elementga teng bo'lsin.
            - Barcha matnlar (title, story, hint) o'zbek tilida bo'lsin.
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
                return Result.failure(IllegalStateException("AI bo‘sh kvest qaytardi."))
            }

            val json = JSONObject(jsonString)
            val title = json.optString("title", "Sirli Orol Kvesti").trim().ifEmpty { "Sirli Orol Kvesti" }
            val story = json.optString("story", "Xazinaga olib boruvchi to‘g‘ri yo‘lni toping!").trim()
            val mode = QuestMode.fromRaw(json.optString("mode", "SEARCH"))
            val rawValuesArray = json.optJSONArray("values")
            val parsedValues = buildList {
                if (rawValuesArray != null) {
                    for (i in 0 until rawValuesArray.length()) {
                        add(rawValuesArray.optInt(i))
                    }
                }
            }.distinct().filter { it in 1..999 }.take(10)

            val safeValues = if (parsedValues.size >= 5) parsedValues else listOf(52, 24, 76, 12, 38, 65, 88)
            var targetValue = json.optInt("targetValue", safeValues.last())

            // Guarantee deterministic playability regardless of model quirks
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
            val questId = "ai_${System.currentTimeMillis()}"

            Result.success(
                QuestDefinition(
                    id = questId,
                    title = title.take(70),
                    story = story,
                    difficultyLabel = "AI Kvest",
                    mode = mode,
                    initialValues = safeValues,
                    targetValue = targetValue,
                    hint = hint,
                    xpReward = 200,
                    isAiGenerated = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quest generation timed out", e)
            Result.failure(IllegalStateException("AI kvest yaratish vaqti tugadi. Qayta urinib ko‘ring.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate AI quest", e)
            Result.failure(e)
        }
    }
}
