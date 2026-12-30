package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.AstroPlainGlossary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AstroPlainGlossaryTest {

    @Test
    fun glossaryEntries_areCompleteUniqueAndPlain() {
        val entries = AstroPlainGlossary.ENTRIES
        assertTrue("Expected >= 30 glossary terms", entries.size >= 30)
        assertEquals(entries.size, entries.map { it.term.lowercase() }.toSet().size)
        entries.forEach { e ->
            assertTrue("Term blank", e.term.isNotBlank())
            assertTrue("Plain meaning blank for ${e.term}", e.plainMeaning.isNotBlank())
        }
        assertNotNull(AstroPlainGlossary.quickMeaning("Shadbala"))
        assertNotNull(AstroPlainGlossary.quickMeaning("Varshphal"))
    }

    @Test
    fun annotateFirstOccurrence_addsMeaningOnceAndSkipsAlreadyAnnotated() {
        val raw = "Your soul planet (Atmakaraka) is Mars. Later Atmakaraka guides courage. Shadbala (already explained) is strong."
        val annotated = AstroPlainGlossary.annotateFirstOccurrence(raw)
        assertFalse("Must not double-annotate inside parentheses", annotated.contains("(Atmakaraka (soul planet))"))
        assertTrue(annotated.contains("Atmakaraka (soul planet)"))
        assertEquals(1, Regex("Atmakaraka \\(soul planet\\)").findAll(annotated).count())
        assertFalse(annotated.contains("Shadbala (6-way planet strength) (already explained)"))
        assertTrue(annotated.contains("Shadbala (already explained)"))
    }

    @Test
    fun label_togglesBetweenSimpleAndClassical() {
        assertEquals("Lagna (Rising Sign)", AstroPlainGlossary.label("Lagna", "Rising Sign", simpleMode = true))
        assertEquals("Lagna", AstroPlainGlossary.label("Lagna", "Rising Sign", simpleMode = false))
    }
}
