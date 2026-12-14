package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.quest.QuestDefinition
import com.example.domain.quest.QuestMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "xazina_prefs")

data class UserSettings(
    val animationSpeed: Float = 1.0f,
    val hapticsEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            animationSpeed = (prefs[Keys.ANIMATION_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun setAnimationSpeed(speed: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ANIMATION_SPEED] = speed.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }
}

@Entity(tableName = "cached_quests")
data class CachedQuestEntity(
    @PrimaryKey val id: String,
    val title: String,
    val story: String,
    val difficultyLabel: String,
    val modeName: String,
    val valuesCsv: String,
    val targetValue: Int,
    val hint: String,
    val xpReward: Int,
    val isAiGenerated: Boolean
) {
    fun toDomain(): QuestDefinition = QuestDefinition(
        id = id,
        title = title,
        story = story,
        difficultyLabel = difficultyLabel,
        mode = QuestMode.fromRaw(modeName),
        initialValues = valuesCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
        targetValue = targetValue,
        hint = hint,
        xpReward = xpReward,
        isAiGenerated = isAiGenerated
    )

    companion object {
        fun fromDomain(quest: QuestDefinition): CachedQuestEntity = CachedQuestEntity(
            id = quest.id,
            title = quest.title,
            story = quest.story,
            difficultyLabel = quest.difficultyLabel,
            modeName = quest.mode.name,
            valuesCsv = quest.initialValues.joinToString(","),
            targetValue = quest.targetValue,
            hint = quest.hint,
            xpReward = quest.xpReward,
            isAiGenerated = quest.isAiGenerated
        )
    }
}

@Dao
interface QuestDao {
    @Query("SELECT * FROM cached_quests")
    fun observeAllQuests(): Flow<List<CachedQuestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(quests: List<CachedQuestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quest: CachedQuestEntity)
}

@Database(entities = [CachedQuestEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questDao(): QuestDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "xazina_labirinti_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
