package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val xp: Long = 0L,
    val bestStreak: Long = 0L,
    val questsCompleted: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedTree(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val values: List<Long> = emptyList(),
    val nodeCount: Long = 0L,
    val treeHeight: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questId: String = "",
    val questTitle: String = "",
    val questMode: String = "SEARCH",
    val stars: Long = 1L,
    val stepsTaken: Long = 1L,
    val xpEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
