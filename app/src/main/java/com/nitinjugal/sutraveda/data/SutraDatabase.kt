package com.nitinjugal.sutraveda.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "birth_profiles")
data class BirthProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fullName: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val timezoneOffsetHours: Double,
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val relationship: String = "Self",
    val relationshipCategory: String = "Self",
    val notes: String = "",
    val isPrimary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cached_calculations",
    foreignKeys = [
        ForeignKey(
            entity = BirthProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId"], unique = true)]
)
data class CachedCalculationEntity(
    @PrimaryKey val profileId: Long,
    val profileSignature: String,
    val lagnaSign: String,
    val moonSign: String,
    val sunSign: String,
    val janmaNakshatra: String,
    val currentMahadasha: String,
    val currentAntardasha: String,
    val moolank: Int,
    val bhagyank: Int,
    val savTotal: Int,
    val jyotishJson: String,
    val summaryJson: String,
    val executionMs: Long,
    val computedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "relationship_analyses",
    foreignKeys = [
        ForeignKey(
            entity = BirthProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["primaryProfileId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BirthProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberProfileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["primaryProfileId"]),
        Index(value = ["memberProfileId"]),
        Index(value = ["primaryProfileId", "memberProfileId", "focusArea"], unique = true)
    ]
)
data class RelationshipAnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val primaryProfileId: Long,
    val memberProfileId: Long,
    val relationshipLabel: String,
    val focusArea: String,
    val overallScore: Int,
    val harmonyBand: String,
    val headline: String,
    val summaryText: String,
    val computedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "knowledge_chunks")
data class KnowledgeChunkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val domain: String, // jyotish, numerology, palmistry, face_reading
    val sourceTitle: String,
    val tags: String,
    val content: String,
    val isUserImported: Boolean = false,
    val folderPath: String = "/kb/jyotish/",
    val vectorJson: String = "[]",
    val ayanamsha: String = "Lahiri / Chitrapaksha",
    val chartSystem: String = "Sidereal Whole-Sign",
    val sourceDataset: String = "BPHS / SutraVeda",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val isUser: Boolean,
    val text: String,
    val spokenText: String,
    val modeLabel: String, // "Voice STT", "Text", "Local RAG"
    val citationsJson: String = "[]",
    val activeToolName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface BirthProfileDao {
    @Query("SELECT * FROM birth_profiles ORDER BY isPrimary DESC, CASE relationshipCategory WHEN 'Self' THEN 0 WHEN 'Family' THEN 1 WHEN 'Career / Work' THEN 2 ELSE 3 END, fullName ASC")
    fun observeAllProfiles(): Flow<List<BirthProfileEntity>>

    @Query("SELECT * FROM birth_profiles WHERE relationshipCategory = :category ORDER BY isPrimary DESC, fullName ASC")
    fun observeProfilesByCategory(category: String): Flow<List<BirthProfileEntity>>

    @Query("SELECT * FROM birth_profiles WHERE isPrimary = 1 LIMIT 1")
    fun observePrimaryProfile(): Flow<BirthProfileEntity?>

    @Query("SELECT * FROM birth_profiles ORDER BY isPrimary DESC, id ASC")
    suspend fun getAllProfilesOnce(): List<BirthProfileEntity>

    @Query("SELECT * FROM birth_profiles WHERE isPrimary = 1 LIMIT 1")
    suspend fun getPrimaryProfile(): BirthProfileEntity?

    @Query("SELECT * FROM birth_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: Long): BirthProfileEntity?

    @Query("SELECT COUNT(*) FROM birth_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: BirthProfileEntity): Long

    @Query("UPDATE birth_profiles SET isPrimary = 0")
    suspend fun clearAllPrimaryFlags()

    @Query("UPDATE birth_profiles SET isPrimary = 1, updatedAt = :now WHERE id = :id")
    suspend fun markPrimary(id: Long, now: Long = System.currentTimeMillis())

    @Transaction
    suspend fun switchPrimaryProfile(id: Long) {
        clearAllPrimaryFlags()
        markPrimary(id)
    }

    @Query("DELETE FROM birth_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: Long)
}

@Dao
interface CachedCalculationDao {
    @Query("SELECT * FROM cached_calculations WHERE profileId = :profileId LIMIT 1")
    fun observeCacheForProfile(profileId: Long): Flow<CachedCalculationEntity?>

    @Query("SELECT * FROM cached_calculations ORDER BY computedAt DESC")
    fun observeAllCaches(): Flow<List<CachedCalculationEntity>>

    @Query("SELECT * FROM cached_calculations WHERE profileId = :profileId LIMIT 1")
    suspend fun getCacheForProfile(profileId: Long): CachedCalculationEntity?

    @Query("SELECT COUNT(*) FROM cached_calculations")
    suspend fun getCacheCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCache(cache: CachedCalculationEntity)

    @Query("DELETE FROM cached_calculations WHERE profileId = :profileId")
    suspend fun deleteCacheForProfile(profileId: Long)
}

@Dao
interface RelationshipAnalysisDao {
    @Query("SELECT * FROM relationship_analyses WHERE primaryProfileId = :primaryId ORDER BY computedAt DESC")
    fun observeAnalysesForPrimary(primaryId: Long): Flow<List<RelationshipAnalysisEntity>>

    @Query("SELECT * FROM relationship_analyses WHERE primaryProfileId = :primaryId AND memberProfileId = :memberId AND focusArea = :focusArea LIMIT 1")
    suspend fun getAnalysis(primaryId: Long, memberId: Long, focusArea: String): RelationshipAnalysisEntity?

    @Query("SELECT COUNT(*) FROM relationship_analyses")
    suspend fun getAnalysisCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnalysis(entity: RelationshipAnalysisEntity): Long

    @Query("DELETE FROM relationship_analyses WHERE primaryProfileId = :profileId OR memberProfileId = :profileId")
    suspend fun deleteAnalysesForProfile(profileId: Long)
}

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM knowledge_chunks ORDER BY isUserImported DESC, domain ASC, id ASC")
    fun observeAllChunks(): Flow<List<KnowledgeChunkEntity>>

    @Query("SELECT * FROM knowledge_chunks")
    suspend fun getAllChunksOnce(): List<KnowledgeChunkEntity>

    @Query("SELECT COUNT(*) FROM knowledge_chunks")
    suspend fun getChunkCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<KnowledgeChunkEntity>)

    @Query("DELETE FROM knowledge_chunks WHERE id = :id")
    suspend fun deleteChunkById(id: Long)

    @Query("DELETE FROM knowledge_chunks WHERE isUserImported = 1")
    suspend fun deleteAllUserImported()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Database(
    entities = [
        BirthProfileEntity::class,
        CachedCalculationEntity::class,
        RelationshipAnalysisEntity::class,
        KnowledgeChunkEntity::class,
        ChatMessageEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SutraDatabase : RoomDatabase() {
    abstract fun birthProfileDao(): BirthProfileDao
    abstract fun cachedCalculationDao(): CachedCalculationDao
    abstract fun relationshipAnalysisDao(): RelationshipAnalysisDao
    abstract fun knowledgeDao(): KnowledgeDao
    abstract fun chatDao(): ChatDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE birth_profiles ADD COLUMN relationship TEXT NOT NULL DEFAULT 'Self'")
                db.execSQL("ALTER TABLE birth_profiles ADD COLUMN relationshipCategory TEXT NOT NULL DEFAULT 'Self'")
                db.execSQL("ALTER TABLE birth_profiles ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE birth_profiles ADD COLUMN isPrimary INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE birth_profiles ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_calculations` (
                        `profileId` INTEGER NOT NULL,
                        `profileSignature` TEXT NOT NULL,
                        `lagnaSign` TEXT NOT NULL,
                        `moonSign` TEXT NOT NULL,
                        `sunSign` TEXT NOT NULL,
                        `janmaNakshatra` TEXT NOT NULL,
                        `currentMahadasha` TEXT NOT NULL,
                        `currentAntardasha` TEXT NOT NULL,
                        `moolank` INTEGER NOT NULL,
                        `bhagyank` INTEGER NOT NULL,
                        `savTotal` INTEGER NOT NULL,
                        `jyotishJson` TEXT NOT NULL,
                        `summaryJson` TEXT NOT NULL,
                        `executionMs` INTEGER NOT NULL,
                        `computedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`),
                        FOREIGN KEY(`profileId`) REFERENCES `birth_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_cached_calculations_profileId` ON `cached_calculations` (`profileId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `relationship_analyses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `primaryProfileId` INTEGER NOT NULL,
                        `memberProfileId` INTEGER NOT NULL,
                        `relationshipLabel` TEXT NOT NULL,
                        `focusArea` TEXT NOT NULL,
                        `overallScore` INTEGER NOT NULL,
                        `harmonyBand` TEXT NOT NULL,
                        `headline` TEXT NOT NULL,
                        `summaryText` TEXT NOT NULL,
                        `computedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`primaryProfileId`) REFERENCES `birth_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`memberProfileId`) REFERENCES `birth_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_analyses_primaryProfileId` ON `relationship_analyses` (`primaryProfileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_analyses_memberProfileId` ON `relationship_analyses` (`memberProfileId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_relationship_analyses_primaryProfileId_memberProfileId_focusArea` ON `relationship_analyses` (`primaryProfileId`, `memberProfileId`, `focusArea`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE knowledge_chunks ADD COLUMN ayanamsha TEXT NOT NULL DEFAULT 'Lahiri / Chitrapaksha'")
                db.execSQL("ALTER TABLE knowledge_chunks ADD COLUMN chartSystem TEXT NOT NULL DEFAULT 'Sidereal Whole-Sign'")
                db.execSQL("ALTER TABLE knowledge_chunks ADD COLUMN sourceDataset TEXT NOT NULL DEFAULT 'BPHS / SutraVeda'")
            }
        }
    }
}
