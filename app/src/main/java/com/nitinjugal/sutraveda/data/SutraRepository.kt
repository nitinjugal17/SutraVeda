package com.nitinjugal.sutraveda.data

import com.nitinjugal.sutraveda.engine.AshtakavargaEngine
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PairRelationshipReport
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

class SutraRepository(private val database: SutraDatabase) {

    val allProfiles: Flow<List<BirthProfile>> = database.birthProfileDao()
        .observeAllProfiles()
        .map { list -> list.map { it.toModel() } }

    val primaryProfile: Flow<BirthProfile?> = database.birthProfileDao()
        .observePrimaryProfile()
        .map { it?.toModel() }

    val allCachedCalculations: Flow<List<CachedCalculationEntity>> =
        database.cachedCalculationDao().observeAllCaches()

    val knowledgeChunks: Flow<List<KnowledgeChunkEntity>> =
        database.knowledgeDao().observeAllChunks()

    val chatMessages: Flow<List<ChatMessageEntity>> =
        database.chatDao().observeMessages()

    fun observeAnalysesForPrimary(primaryId: Long): Flow<List<RelationshipAnalysisEntity>> =
        database.relationshipAnalysisDao().observeAnalysesForPrimary(primaryId)

    suspend fun ensureSeeded() {
        if (database.knowledgeDao().getChunkCount() == 0) {
            val enriched = SeedKnowledgeBase.initialChunks.map { c ->
                val folder = folderForDomain(c.domain)
                val vec = LocalRagEngine.computeLocalEmbeddingJson("${c.tags} ${c.sourceTitle} ${c.content}")
                c.copy(folderPath = folder, vectorJson = vec)
            }
            database.knowledgeDao().insertChunks(enriched)
        }
        // Ensure at least one profile is marked primary if profiles exist (e.g., post-migration)
        val existing = database.birthProfileDao().getAllProfilesOnce()
        if (existing.isNotEmpty() && existing.none { it.isPrimary }) {
            database.birthProfileDao().switchPrimaryProfile(existing.first().id)
        }
    }

    suspend fun getAllChunksSnapshot(): List<KnowledgeChunkEntity> =
        database.knowledgeDao().getAllChunksOnce()

    suspend fun getAllProfilesSnapshot(): List<BirthProfile> =
        database.birthProfileDao().getAllProfilesOnce().map { it.toModel() }

    suspend fun getProfileById(id: Long): BirthProfile? =
        database.birthProfileDao().getProfileById(id)?.toModel()

    suspend fun getPrimaryProfileOnce(): BirthProfile? =
        database.birthProfileDao().getPrimaryProfile()?.toModel()
            ?: database.birthProfileDao().getAllProfilesOnce().firstOrNull()?.toModel()

    /**
     * Saves the primary (active) birth profile, keeping its existing id or defaulting to 1L.
     */
    suspend fun saveProfile(profile: BirthProfile): Long {
        val currentPrimary = database.birthProfileDao().getPrimaryProfile()
        val targetId = when {
            profile.id > 0L && database.birthProfileDao().getProfileById(profile.id) != null -> profile.id
            currentPrimary != null -> currentPrimary.id
            else -> 1L
        }
        val entity = profile.copy(
            id = targetId,
            isPrimary = true,
            relationship = profile.relationship.ifBlank { "Self" },
            relationshipCategory = profile.relationshipCategory.ifBlank { "Self" }
        ).toEntity()
        val savedId = database.birthProfileDao().upsertProfile(entity)
        database.birthProfileDao().switchPrimaryProfile(savedId)
        return savedId
    }

    /**
     * Adds or updates a family member, partner, friend, colleague, or mentor profile in Room.
     */
    suspend fun saveMemberProfile(profile: BirthProfile): Long {
        val existing = if (profile.id > 0L) database.birthProfileDao().getProfileById(profile.id) else null
        val isPrimaryFlag = existing?.isPrimary ?: (database.birthProfileDao().getProfileCount() == 0)
        val savedId = database.birthProfileDao().upsertProfile(
            profile.copy(
                id = if (existing != null) existing.id else 0L,
                isPrimary = isPrimaryFlag
            ).toEntity(createdAt = existing?.createdAt ?: System.currentTimeMillis())
        )
        if (isPrimaryFlag) {
            database.birthProfileDao().switchPrimaryProfile(savedId)
        }
        return savedId
    }

    suspend fun switchPrimaryProfile(profileId: Long) {
        database.birthProfileDao().switchPrimaryProfile(profileId)
    }

    suspend fun deleteMemberProfile(profileId: Long): Boolean {
        val all = database.birthProfileDao().getAllProfilesOnce()
        if (all.size <= 1) return false
        val target = all.firstOrNull { it.id == profileId } ?: return false
        database.relationshipAnalysisDao().deleteAnalysesForProfile(profileId)
        database.cachedCalculationDao().deleteCacheForProfile(profileId)
        database.birthProfileDao().deleteProfileById(profileId)
        if (target.isPrimary) {
            val next = database.birthProfileDao().getAllProfilesOnce().firstOrNull()
            if (next != null) {
                database.birthProfileDao().switchPrimaryProfile(next.id)
            }
        }
        return true
    }

    /**
     * Stores full deterministic calculation output in Room for instant offline recall.
     */
    suspend fun cacheCalculation(profile: BirthProfile, summary: PipelineRunSummary) {
        val j = summary.jyotish
        val n = summary.numerology
        val savTotal = j.ashtakavargaReport?.grandTotal
            ?: AshtakavargaEngine.compute(j.planets, j.lagnaSignIndex).grandTotal
        val summaryJson = JSONObject().apply {
            put("profile_name", profile.fullName)
            put("relationship", profile.relationship)
            put("lagna", j.lagnaSignName)
            put("moon_sign", j.moonSign)
            put("sun_sign", j.sunSign)
            put("nakshatra", j.janmaNakshatra)
            put("mahadasha", j.currentMahadasha)
            put("antardasha", j.currentAntardasha)
            put("moolank", n.moolank)
            put("bhagyank", n.bhagyank)
            put("personal_year", n.personalYear)
            put("chaldean_total", n.chaldeanTotal)
            put("sav_total", savTotal)
            put("palm_element", summary.palmistry.handElement)
            put("face_archetype", summary.faceReading.faceArchetype)
        }.toString()

        database.cachedCalculationDao().upsertCache(
            CachedCalculationEntity(
                profileId = profile.id,
                profileSignature = profile.signatureKey(),
                lagnaSign = j.lagnaSignName,
                moonSign = j.moonSign,
                sunSign = j.sunSign,
                janmaNakshatra = j.janmaNakshatra,
                currentMahadasha = j.currentMahadasha,
                currentAntardasha = j.currentAntardasha,
                moolank = n.moolank,
                bhagyank = n.bhagyank,
                savTotal = savTotal,
                jyotishJson = j.jsonPayload,
                summaryJson = summaryJson,
                executionMs = summary.totalParallelMs,
                computedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getCachedCalculation(profileId: Long): CachedCalculationEntity? =
        database.cachedCalculationDao().getCacheForProfile(profileId)

    suspend fun saveRelationshipAnalysis(report: PairRelationshipReport) {
        database.relationshipAnalysisDao().upsertAnalysis(
            RelationshipAnalysisEntity(
                primaryProfileId = report.primaryProfile.id,
                memberProfileId = report.memberProfile.id,
                relationshipLabel = report.relationshipType.label,
                focusArea = report.focus.id,
                overallScore = report.overallScore,
                harmonyBand = report.harmonyBand,
                headline = report.headline,
                summaryText = buildString {
                    appendLine(report.headline)
                    appendLine("Career: ${report.careerCollaborationTip}")
                    appendLine("Family: ${report.familyDynamicsTip}")
                    append("Timing: ${report.sharedTimingSummary}")
                },
                computedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveMessage(message: ChatMessageEntity) {
        database.chatDao().insertMessage(message)
    }

    suspend fun clearConversation() {
        database.chatDao().clearAll()
    }

    suspend fun indexDocument(
        domain: String,
        title: String,
        content: String,
        externalEmbeddingJson: String? = null
    ): Int {
        val sections = content.replace("\r\n", "\n")
            .split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.length >= 20 }

        val blocks = if (sections.isEmpty()) {
            listOf(content.trim().take(600)).filter { it.isNotEmpty() }
        } else {
            val grouped = mutableListOf<String>()
            val current = StringBuilder()
            for (item in sections) {
                if (current.length + item.length > 500 && current.isNotEmpty()) {
                    grouped.add(current.toString().trim())
                    current.clear()
                }
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(item)
            }
            if (current.isNotEmpty()) grouped.add(current.toString().trim())
            grouped.take(50)
        }

        if (blocks.isEmpty()) return 0
        val folder = folderForDomain(domain)

        val records = blocks.mapIndexed { i, text ->
            val tagWords = text.lowercase()
                .replace(Regex("[^a-z0-9 ]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length > 4 }
                .distinct()
                .take(6)
                .joinToString(" ")
            val vec = if (i == 0 && !externalEmbeddingJson.isNullOrBlank()) {
                externalEmbeddingJson
            } else {
                LocalRagEngine.computeLocalEmbeddingJson("$domain $tagWords $text")
            }
            KnowledgeChunkEntity(
                domain = domain,
                sourceTitle = if (blocks.size == 1) title else "$title • Section ${i + 1}",
                tags = "$domain custom $tagWords",
                content = text,
                isUserImported = true,
                folderPath = folder,
                vectorJson = vec
            )
        }
        database.knowledgeDao().insertChunks(records)
        return records.size
    }

    private fun folderForDomain(domain: String): String = when (domain) {
        "jyotish" -> "/kb/jyotish/"
        "numerology" -> "/kb/numerology/"
        "palmistry" -> "/kb/samudrika_palm/"
        "face_reading" -> "/kb/samudrika_face/"
        else -> "/kb/custom/"
    }

    suspend fun removeChunk(id: Long) {
        database.knowledgeDao().deleteChunkById(id)
    }

    private fun BirthProfileEntity.toModel() = BirthProfile(
        id = id,
        fullName = fullName,
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        timezoneOffsetHours = timezoneOffsetHours,
        latitude = latitude,
        longitude = longitude,
        cityName = cityName,
        relationship = relationship,
        relationshipCategory = relationshipCategory,
        notes = notes,
        isPrimary = isPrimary
    )

    private fun BirthProfile.toEntity(createdAt: Long = System.currentTimeMillis()) = BirthProfileEntity(
        id = id,
        fullName = fullName,
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        timezoneOffsetHours = timezoneOffsetHours,
        latitude = latitude,
        longitude = longitude,
        cityName = cityName,
        relationship = relationship,
        relationshipCategory = relationshipCategory,
        notes = notes,
        isPrimary = isPrimary,
        createdAt = createdAt,
        updatedAt = System.currentTimeMillis()
    )
}
