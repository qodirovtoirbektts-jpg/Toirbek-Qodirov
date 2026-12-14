package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TreasureRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthenticatedUid(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Foydalanuvchi Google orqali kirishi shart.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Faol hisob o'zgargan; yozish bekor qilindi.")
        }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireAuthenticatedUid(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedTrees(userId: String): Flow<List<SavedTree>> = flow {
        val uid = requireAuthenticatedUid(userId)
        val path = "users/$uid/saved_trees"
        emitAll(
            db.collection("users").document(uid).collection("saved_trees")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedTree::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeQuestProgress(userId: String): Flow<List<QuestProgress>> = flow {
        val uid = requireAuthenticatedUid(userId)
        val path = "users/$uid/quest_progress"
        emitAll(
            db.collection("users").document(uid).collection("quest_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuestProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, rawDisplayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val safeName = rawDisplayName.orEmpty().trim().ifEmpty { "Sarguzashtchi" }.take(50)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "xp" to 0L,
                    "bestStreak" to 0L,
                    "questsCompleted" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTree(
        userId: String,
        title: String,
        values: List<Int>,
        treeHeight: Int
    ): Result<Unit> {
        var path = "users/$userId/saved_trees"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..60) { "Xarita nomi 1–60 belgi bo‘lishi kerak." }
            require(values.size in 1..31) { "Orollar soni 1–31 oralig‘ida bo‘lishi kerak." }
            val safeHeight = treeHeight.coerceIn(1, 31)
            val docRef = db.collection("users").document(uid).collection("saved_trees").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "values" to values.map { it.toLong() },
                "nodeCount" to values.size.toLong(),
                "treeHeight" to safeHeight.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTree(userId: String, treeId: String): Result<Unit> {
        val path = "users/$userId/saved_trees/$treeId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(treeId.isNotBlank()) { "Tree ID bo‘sh bo‘lmasligi kerak." }
            db.collection("users").document(uid).collection("saved_trees").document(treeId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordQuestCompletion(
        userId: String,
        questId: String,
        questTitle: String,
        questMode: String,
        stars: Int,
        stepsTaken: Int,
        xpEarned: Int,
        currentStreak: Int
    ): Result<Unit> {
        val safeQuestId = questId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "quest_1" }
        val questPath = "users/$userId/quest_progress/$safeQuestId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val safeTitle = questTitle.trim().ifEmpty { "Kvest" }.take(80)
            val safeMode = if (questMode in setOf("SEARCH", "INSERT", "INORDER", "PREORDER", "POSTORDER")) {
                questMode
            } else {
                "SEARCH"
            }
            val safeStars = stars.coerceIn(1, 3).toLong()
            val safeSteps = stepsTaken.coerceIn(1, 500).toLong()
            val safeXp = xpEarned.coerceIn(0, 1000).toLong()

            val userRef = db.collection("users").document(uid)
            val questRef = userRef.collection("quest_progress").document(safeQuestId)

            val existingQuest = questRef.get().await()
            val isFirstCompletion = !existingQuest.exists()
            val previousBestStars = (existingQuest.getLong("stars") ?: 0L)

            if (isFirstCompletion) {
                questRef.set(
                    mapOf(
                        "userId" to uid,
                        "questId" to safeQuestId,
                        "questTitle" to safeTitle,
                        "questMode" to safeMode,
                        "stars" to safeStars,
                        "stepsTaken" to safeSteps,
                        "xpEarned" to safeXp,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                questRef.update(
                    mapOf(
                        "questTitle" to safeTitle,
                        "questMode" to safeMode,
                        "stars" to maxOf(previousBestStars, safeStars),
                        "stepsTaken" to safeSteps,
                        "xpEarned" to safeXp,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update profile XP and streak safely
            val profileSnap = userRef.get().await()
            if (profileSnap.exists()) {
                val prevXp = (profileSnap.getLong("xp") ?: 0L)
                val prevStreak = (profileSnap.getLong("bestStreak") ?: 0L)
                val prevCompleted = (profileSnap.getLong("questsCompleted") ?: 0L)
                val awardedXp = if (isFirstCompletion) safeXp else (safeXp / 3L)
                val nextXp = (prevXp + awardedXp).coerceAtMost(1_000_000L)
                val nextStreak = maxOf(prevStreak, currentStreak.toLong()).coerceAtMost(10_000L)
                val nextCompleted = (if (isFirstCompletion) prevCompleted + 1L else prevCompleted).coerceAtMost(10_000L)

                userRef.update(
                    mapOf(
                        "xp" to nextXp,
                        "bestStreak" to nextStreak,
                        "questsCompleted" to nextCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, questPath)
            Result.failure(e)
        }
    }
}
