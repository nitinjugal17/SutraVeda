package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItihasaShlokaEngineTest {

    @Test
    fun curatedLibrary_containsVerifiedFieldsAndEpics() {
        val all = ItihasaShlokaEngine.ALL_SHLOKAS
        assertTrue("Expected at least 20 classical verses", all.size >= 20)

        val ids = all.map { it.id }.toSet()
        assertEquals("Every shloka must have a unique id", all.size, ids.size)

        val epics = all.map { it.epic }.toSet()
        assertTrue("Must include Mahabharata verses", "Mahabharata" in epics)
        assertTrue("Must include Ramayana verses", "Ramayana" in epics)
        assertTrue("Must include Vedic Mangala verses", "Vedic Mangala" in epics)

        all.forEach { s ->
            assertTrue("sourceTitle blank for ${s.id}", s.sourceTitle.isNotBlank())
            assertTrue("devanagari blank for ${s.id}", s.devanagari.isNotBlank())
            assertTrue("transliteration blank for ${s.id}", s.transliteration.isNotBlank())
            assertTrue("meaning blank for ${s.id}", s.meaning.isNotBlank())
            assertTrue("lifeLesson blank for ${s.id}", s.lifeLesson.isNotBlank())
            assertTrue("topicTags empty for ${s.id}", s.topicTags.isNotEmpty())
        }
    }

    @Test
    fun selectShloka_matchesTopicAndRotatesCleanly() {
        val career0 = ItihasaShlokaEngine.selectShloka("career", "Saturn", seedOffset = 0)
        val career1 = ItihasaShlokaEngine.selectShloka("career", "Saturn", seedOffset = 1)
        assertTrue("Expected career/karma/dasha tag on ${career0.id}", "career" in career0.topicTags)
        assertNotEquals("Rotation should pick a different verse on adjacent seed", career0.id, career1.id)

        val marriage0 = ItihasaShlokaEngine.selectShloka("marriage", "Venus", seedOffset = 0)
        assertTrue("Expected marriage/love/family tag on ${marriage0.id}", "marriage" in marriage0.topicTags || "love" in marriage0.topicTags)

        val nadi0 = ItihasaShlokaEngine.selectShloka("nadi", "Jupiter", seedOffset = 0)
        assertTrue("Expected nadi tag on ${nadi0.id}", "nadi" in nadi0.topicTags)
    }

    @Test
    fun selectOpeningAndClosing_returnsDistinctUpliftingPair() {
        repeat(6) { idx ->
            val (opening, closing) = ItihasaShlokaEngine.selectOpeningAndClosing(
                topic = if (idx % 2 == 0) "career" else "marriage",
                mahadashaPlanet = if (idx % 2 == 0) "Jupiter" else "Moon"
            )
            assertNotEquals("Opening and closing shloka must differ", opening.id, closing.id)
            assertTrue("Closing shloka must carry closing tag", "closing" in closing.topicTags)
        }
    }

    @Test
    fun friendlyJyotishaLabel_mapsAllKnownTechnicalIds() {
        val rawIds = listOf(
            "Local RAG",
            "Ollama Local",
            "Text",
            "Voice STT",
            "cross_domain_rag_router",
            "circle_relationship",
            "nadi_jyotish.get_full_nadi_report",
            "career_synthesis",
            "relationship_synthesis",
            "check_gochar_transits",
            "get_active_dasha",
            "get_ashtakavarga",
            "loshu_remedies",
            "analyze_mounts",
            "face_reading",
            "calculation_audit_trail",
            "birth_time_sensitivity"
        )
        rawIds.forEach { raw ->
            val friendly = ItihasaShlokaEngine.friendlyJyotishaLabel(raw)
            assertTrue("Friendly label blank for $raw", friendly.isNotBlank())
            assertFalse("Friendly label leaked underscore for $raw -> $friendly", friendly.contains('_'))
            assertFalse("Friendly label leaked dot for $raw -> $friendly", friendly.contains('.'))
            assertFalse("Friendly label leaked RAG for $raw -> $friendly", friendly.contains("RAG"))
            assertFalse("Friendly label leaked Ollama for $raw -> $friendly", friendly.contains("Ollama"))
        }
    }

    @Test
    fun fetchFreshGitaVerseOrFallback_returnsValidVerseOfflineOrOnline() = runBlocking {
        val entry = ItihasaShlokaEngine.fetchFreshGitaVerseOrFallback(seedOffset = 0)
        assertTrue(entry.devanagari.isNotBlank())
        assertTrue(entry.meaning.isNotBlank())
        assertTrue(entry.sourceTitle.isNotBlank())
    }
}
