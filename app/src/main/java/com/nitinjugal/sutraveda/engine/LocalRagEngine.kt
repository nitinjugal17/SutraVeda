package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.data.KnowledgeChunkEntity
import com.nitinjugal.sutraveda.model.DomainType
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.model.RagCitation
import java.util.Locale
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Deterministic Unified Local RAG Engine & Cross-Domain Synthesizer.
 * Uses pure on-device TF-IDF + character/word n-gram cosine similarity over Room chunks
 * (including user-imported .txt / .md textbooks) with zero cloud API calls.
 */
object LocalRagEngine {

    private val STOP_WORDS = setOf(
        "the", "and", "for", "that", "this", "with", "from", "your", "are", "was",
        "were", "have", "has", "about", "what", "when", "where", "how", "why", "who",
        "can", "will", "into", "over", "tell", "give", "show", "my", "me", "of", "in", "to", "a", "is", "on"
    )

    fun search(
        query: String,
        chunks: List<KnowledgeChunkEntity>,
        domainFilter: String? = null,
        topKPerDomain: Int = 3,
        ayanamshaFilter: String? = null,
        chartSystemFilter: String? = null
    ): List<RagCitation> {
        if (chunks.isEmpty() || query.isBlank()) return emptyList()
        var pool = if (domainFilter.isNullOrBlank()) chunks else chunks.filter { it.domain == domainFilter }
        if (!ayanamshaFilter.isNullOrBlank()) {
            pool = pool.filter { it.ayanamsha.equals(ayanamshaFilter, ignoreCase = true) }
        }
        if (!chartSystemFilter.isNullOrBlank()) {
            pool = pool.filter { it.chartSystem.equals(chartSystemFilter, ignoreCase = true) }
        }
        if (pool.isEmpty()) return emptyList()

        val docTokens = pool.map { tokenize("${it.tags} ${it.sourceTitle} ${it.content}") }
        val df = mutableMapOf<String, Int>()
        docTokens.forEach { tokens ->
            tokens.toSet().forEach { t -> df[t] = (df[t] ?: 0) + 1 }
        }
        val nDocs = pool.size.toDouble()
        fun idf(term: String): Double = ln((nDocs + 1.0) / ((df[term] ?: 0) + 1.0)) + 1.0

        val qTokens = tokenize(query)
        if (qTokens.isEmpty()) return emptyList()
        val qVec = buildTfIdfVector(qTokens, ::idf)
        val qDense = computeLocalEmbedding(query)

        val scored = pool.mapIndexed { idx, chunk ->
            val dVec = buildTfIdfVector(docTokens[idx], ::idf)
            val simTfIdf = cosine(qVec, dVec)
            val simDense = denseCosine(qDense, parseVector(chunk.vectorJson))
            val tagBoost = qTokens.count { chunk.tags.contains(it, ignoreCase = true) } * 0.08f
            val finalScore = (simTfIdf.toFloat() * 0.65f + simDense * 0.35f + tagBoost).coerceIn(0f, 0.99f)
            RagCitation(
                id = chunk.id,
                domain = chunk.domain,
                sourceTitle = chunk.sourceTitle,
                tags = chunk.tags,
                snippet = chunk.content,
                score = finalScore,
                folderPath = chunk.folderPath,
                ayanamsha = chunk.ayanamsha,
                chartSystem = chunk.chartSystem,
                sourceDataset = chunk.sourceDataset
            )
        }.filter { it.score > 0.02f }
            .sortedByDescending { it.score }

        return if (domainFilter != null) {
            scored.take(topKPerDomain)
        } else {
            scored.groupBy { it.domain }
                .values
                .flatMap { it.take(topKPerDomain) }
                .sortedByDescending { it.score }
        }
    }

    /**
     * Deterministic Query Router mapping extracted JSON tags across all 4 disciplines
     * into explicit targeted retrieval queries per /kb/ folder.
     */
    fun buildDeterministicQueries(summary: PipelineRunSummary): List<Pair<String, String>> = listOf(
        "jyotish" to "${summary.jyotish.lagnaSignName} Lagna ${summary.jyotish.currentMahadasha} Mahadasha ${summary.jyotish.yogas.firstOrNull()?.name.orEmpty()}",
        "palmistry" to "${summary.palmistry.handElement} hand dominant ${summary.palmistry.dominantMount} mount",
        "numerology" to "Moolank ${summary.numerology.moolank} Bhagyank ${summary.numerology.bhagyank} Lo Shu",
        "face_reading" to "${summary.faceReading.faceArchetype} balanced facial thirds symmetry"
    )

    fun computeLocalEmbeddingJson(text: String, dims: Int = 64): String {
        val vec = computeLocalEmbedding(text, dims)
        return vec.joinToString(prefix = "[", postfix = "]") { String.format(Locale.US, "%.4f", it) }
    }

    private fun computeLocalEmbedding(text: String, dims: Int = 64): FloatArray {
        val vec = FloatArray(dims)
        val tokens = tokenize(text)
        tokens.forEach { tok ->
            val h1 = (tok.hashCode() and 0x7FFFFFFF) % dims
            vec[h1] += 1f
            if (tok.length >= 3) {
                for (i in 0..tok.length - 3) {
                    val tri = tok.substring(i, i + 3)
                    val h2 = (tri.hashCode() and 0x7FFFFFFF) % dims
                    vec[h2] += 0.35f
                }
            }
        }
        val norm = sqrt(vec.sumOf { (it * it).toDouble() }).toFloat()
        if (norm > 1e-6f) {
            for (i in vec.indices) vec[i] /= norm
        }
        return vec
    }

    private fun parseVector(json: String): FloatArray {
        if (json.length < 4) return FloatArray(0)
        return runCatching {
            val cleaned = json.trim().removePrefix("[").removeSuffix("]")
            if (cleaned.isBlank()) return FloatArray(0)
            cleaned.split(',').map { it.trim().toFloat() }.toFloatArray()
        }.getOrDefault(FloatArray(0))
    }

    private fun denseCosine(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || b.isEmpty() || a.size != b.size) return 0f
        var dot = 0f
        var magA = 0f
        var magB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            magA += a[i] * a[i]
            magB += b[i] * b[i]
        }
        val denom = sqrt((magA * magB).toDouble()).toFloat()
        return if (denom < 1e-6f) 0f else (dot / denom).coerceIn(0f, 1f)
    }

    /**
     * Routes a natural voice/chat question across all 4 extracted feature modules,
     * invokes MCP-style deterministic inspection tools, queries the local Room RAG index,
     * and synthesizes both a richly formatted chat reply and a natural spoken TTS summary.
     */
    fun answerCrossDomain(
        question: String,
        summary: PipelineRunSummary?,
        chunks: List<KnowledgeChunkEntity>,
        domainFilter: String? = null,
        profile: com.nitinjugal.sutraveda.model.BirthProfile? = null,
        circleMembers: List<com.nitinjugal.sutraveda.model.CircleMemberSnapshot> = emptyList(),
        focusedMemberId: Long? = null,
        ayanamshaFilter: String? = null
    ): Pair<RagAnswer, String> {
        val q = question.lowercase()
        val scopedDomain = domainFilter?.takeIf { it.isNotBlank() }
        val toolUsed = OracleConversationalEngine.detectTool(q, scopedDomain)

        // Keep question tokens dominant (3x) so static profile tags don't drown out user intent
        val routedQuery = buildString {
            append(question); append(' ')
            append(question); append(' ')
            append(question)
            if (summary != null) {
                val targetDomain = scopedDomain ?: when {
                    toolUsed.startsWith("hasta_samudrika") -> DomainType.PALMISTRY.id
                    toolUsed.startsWith("mukh_samudrika") -> DomainType.FACE_READING.id
                    toolUsed.startsWith("ank_jyotish") -> DomainType.NUMEROLOGY.id
                    toolUsed.contains("cross_domain") -> null
                    else -> DomainType.JYOTISH.id
                }
                when (targetDomain) {
                    DomainType.JYOTISH.id -> {
                        append(' '); append(summary.jyotish.extractedTags.take(4).joinToString(" "))
                    }
                    DomainType.NUMEROLOGY.id -> {
                        append(' '); append(summary.numerology.extractedTags.take(4).joinToString(" "))
                    }
                    DomainType.PALMISTRY.id -> {
                        append(' '); append(summary.palmistry.extractedTags.take(4).joinToString(" "))
                    }
                    DomainType.FACE_READING.id -> {
                        append(' '); append(summary.faceReading.extractedTags.take(4).joinToString(" "))
                    }
                    else -> {
                        append(' '); append(summary.jyotish.lagnaSignName)
                        append(' '); append(summary.jyotish.currentMahadasha)
                        append(' '); append(summary.numerology.moolank)
                    }
                }
            }
        }

        val citations = search(
            query = routedQuery,
            chunks = chunks,
            domainFilter = scopedDomain,
            topKPerDomain = if (scopedDomain != null) 5 else 2,
            ayanamshaFilter = ayanamshaFilter
        ).take(5)

        if (summary == null) {
            val scopeNote = scopedDomain?.let { " in ${it.replace('_', ' ')}" }.orEmpty()
            val text = "Your offline knowledge base is ready with ${chunks.size} classical Shastra chunks$scopeNote. " +
                "Open the Profile tab to enter your birth details (or load the sample chart) so I can link your exact Vedic chart, numerology, palm, and face together."
            return Pair(RagAnswer(text, citations, toolUsed), OracleConversationalEngine.humanizeForSpeech(text))
        }

        // Route Nadi Astrology queries (Deva Keralam D150, Bhrigu Nandi Nadi, 16 Kandams, Nadi Dosha) directly
        val nadiKeywords = listOf("nadi", "bnn", "bhrigu", "d150", "kandam", "deva keralam", "agastya", "chandra kala", "thumbprint", "angushta")
        if (nadiKeywords.any { q.contains(it) }) {
            val nadi = NadiAstrologyEngine.analyze(profile, summary.jyotish)
            val disp = buildString {
                appendLine("Nadi Astrology Reading (${profile?.fullName ?: "Active Chart"})")
                appendLine("• Lagna D150 Nadi Amsha: ${nadi.lagnaAmsha.amshaName} (#${nadi.lagnaAmsha.amshaNumber}/150) — ${nadi.lagnaAmsha.modality}, ${nadi.lagnaAmsha.bhagaHalf}")
                appendLine("• Birth Nadi & Dosha: ${nadi.birthNadiGroup} (${nadi.birthAyurvedicDosha}) • ${summary.jyotish.janmaNakshatra} P${summary.jyotish.janmaPada}")
                appendLine()
                appendLine("Bhrigu Nandi Nadi (BNN) Trines")
                nadi.bnnTrines.filter { it.orderedPlanets.isNotEmpty() }.forEach { t ->
                    appendLine("• ${t.element}: ${t.orderedPlanets.joinToString(" → ")}")
                    t.keyCombinations.take(2).forEach { appendLine("  - $it") }
                }
                appendLine()
                appendLine("Top Nakshatra Nadi Event Activations (${summary.jyotish.currentMahadasha}–${summary.jyotish.currentAntardasha})")
                nadi.nakshatraNadiEvents.sortedByDescending { it.score }.take(4).forEach { ev ->
                    appendLine("• ${ev.eventName} (${ev.requiredHouses.joinToString("-")}): ${ev.score}/100 — ${ev.verdict}")
                }
                appendLine()
                appendLine("Shanti / Remedial Kandam Highlight")
                nadi.kandams16.firstOrNull { it.number == 13 }?.let { k13 ->
                    appendLine("• ${k13.title}: ${k13.liveInsight} Remedy: ${k13.gentleRemedy}")
                }
                appendLine()
                append("Tip: Open Explore → Nadi Astrology Studio for all 150 Nadi Amshas, full 16 Kandams, 108 thumbprint categories & Nadi Dosha circle check.")
            }.trim()
            val topTrine = nadi.bnnTrines.maxByOrNull { it.orderedPlanets.size }
            val spoke = "Your Deva Keralam Lagna Nadi Amsha is ${nadi.lagnaAmsha.amshaName}, number ${nadi.lagnaAmsha.amshaNumber} of 150, and your birth Nadi is ${nadi.birthNadiGroup} (${nadi.birthAyurvedicDosha}). " +
                (topTrine?.let { "Your strongest Bhrigu Nandi trine is ${it.element}, containing ${it.orderedPlanets.joinToString(", ")}. " } ?: "") +
                "Open Explore and tap Nadi Astrology Studio to explore all 16 Kandams, Bhrigu Nandi life cycles, and Nadi Dosha matching."
            return Pair(RagAnswer(disp, citations, "nadi_jyotish.get_full_nadi_report"), OracleConversationalEngine.humanizeForSpeech(spoke))
        }

        // Route family / colleague / friend / member-focused queries to CircleRelationshipEngine
        if (profile != null && CircleRelationshipEngine.isCircleOrRelationshipQuery(question, circleMembers, focusedMemberId)) {
            val (cText, cSpoken) = CircleRelationshipEngine.buildOracleCircleAnswer(
                question = question,
                primary = profile,
                primaryJyotish = summary.jyotish,
                primaryNum = summary.numerology,
                members = circleMembers,
                focusedMemberId = focusedMemberId
            )
            return Pair(
                RagAnswer(cText, citations, "sutraveda.circle_relationship_oracle"),
                cSpoken
            )
        }

        val synthesis = OracleConversationalEngine.synthesize(
            question = question,
            profile = profile,
            summary = summary,
            citations = citations,
            scopedDomain = scopedDomain
        )
        return Pair(
            RagAnswer(synthesis.displayText, citations, synthesis.toolName),
            synthesis.spokenText
        )
    }

    data class RagAnswer(
        val text: String,
        val citations: List<RagCitation>,
        val toolName: String
    )

    private fun tokenize(input: String): List<String> =
        input.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }

    private fun buildTfIdfVector(tokens: List<String>, idf: (String) -> Double): Map<String, Double> {
        val counts = mutableMapOf<String, Int>()
        tokens.forEach { counts[it] = (counts[it] ?: 0) + 1 }
        val maxFreq = counts.values.maxOrNull()?.toDouble() ?: 1.0
        return counts.mapValues { (term, c) -> (0.5 + 0.5 * (c / maxFreq)) * idf(term) }
    }

    private fun cosine(a: Map<String, Double>, b: Map<String, Double>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var dot = 0.0
        var magA = 0.0
        var magB = 0.0
        a.forEach { (k, v) ->
            magA += v * v
            val bv = b[k]
            if (bv != null) dot += v * bv
        }
        b.values.forEach { v -> magB += v * v }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom == 0.0) 0.0 else dot / denom
    }
}
