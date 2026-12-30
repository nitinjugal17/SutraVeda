package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.engine.AppLocalization
import com.nitinjugal.sutraveda.engine.OracleLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLocalizationTest {

    @Test
    fun translateAppUi_isOptionalAndDefaultsOff() {
        val defaults = VoiceSettings()
        assertFalse("Full UI translation must be optional (default false)", defaults.translateAppUi)
    }

    @Test
    fun allTwelveLanguages_haveCompleteConsistentNonBlankFeatureNames() {
        val allLangs = OracleLanguage.entries
        assertEquals(12, allLangs.size)

        allLangs.forEach { lang ->
            val s = AppLocalization.stringsFor(lang)
            assertEquals("languageId mismatch for ${lang.id}", lang.id, s.languageId)
            val fields = listOf(
                s.navOracle, s.navCharts, s.navExplore, s.navLibrary, s.navProfile,
                s.domainAll, s.domainJyotish, s.domainAnka, s.domainPalm, s.domainFace,
                s.oracleTitle, s.oracleSubtitle, s.voiceButton, s.linkedPrefix,
                s.addCircleChip, s.circleChip, s.allCircleLabel, s.shastraReferencesLabel,
                s.languageDialogTitle, s.translateUiTitle, s.translateUiDesc,
                s.activeLabel, s.closeLabel, s.listeningLabel, s.speakingLabel,
                s.yourQuestionLabel, s.synthesizedLabel, s.readMoreLabel, s.nextShlokaCd,
                s.chartsTitle, s.chartsSubtitle, s.chartsEmptyTitle, s.chartsEmptyBody,
                s.sampleChartBtn, s.enterBirthInfoBtn,
                s.exploreTitleSuffix, s.exploreTabLifeMap, s.exploreTabSkandhas,
                s.exploreTabBodyVastu, s.exploreTabRemedies, s.nadiStudioChip,
                s.nadiTitle, s.nadiTabD150, s.nadiTabBnn, s.nadiTabEvents,
                s.nadiTabKandams, s.nadiTabDosha,
                s.libraryTitle, s.librarySubtitleSuffix, s.importBtn, s.searchPlaceholder,
                s.searchBtn, s.allLabel, s.shlokaReaderTitle, s.fetchFreshGitaBtn,
                s.epicMahabharata, s.epicRamayana, s.epicVedic,
                s.profileTitle, s.profileSubtitle, s.vaultTitle, s.birthDetailsTitle,
                s.saveRecompileBtn, s.circleTitle, s.settingsTitle,
                s.simpleModeTitle, s.darkThemeTitle, s.oracleLangHeader,
                s.voiceSectionTitle, s.speakAloudLabel, s.previewVoiceBtn,
                s.advancedToolsTitle, s.voiceAskInWriting, s.voiceMicReady
            )
            fields.forEach { value ->
                assertTrue("Blank localized string in ${lang.id}", value.isNotBlank())
            }
            if (lang != OracleLanguage.ENGLISH) {
                assertNotEquals("navOracle should localize for ${lang.id}", AppLocalization.ENGLISH.navOracle, s.navOracle)
                assertNotEquals("navCharts should localize for ${lang.id}", AppLocalization.ENGLISH.navCharts, s.navCharts)
                assertNotEquals("libraryTitle should localize for ${lang.id}", AppLocalization.ENGLISH.libraryTitle, s.libraryTitle)
                assertNotEquals("translateUiTitle should localize for ${lang.id}", AppLocalization.ENGLISH.translateUiTitle, s.translateUiTitle)
            }
        }
    }

    @Test
    fun localizedBadge_usesConsistentRegionalNamesForCanonicalModes() {
        val hi = AppLocalization.stringsFor(OracleLanguage.HINDI)
        val sbp = AppLocalization.stringsFor(OracleLanguage.ODIA_SAMBALPURI)
        assertEquals(hi.yourQuestionLabel, AppLocalization.localizedBadge("Text", hi))
        assertEquals(hi.synthesizedLabel, AppLocalization.localizedBadge("cross_domain_rag_router", hi))
        assertEquals(sbp.yourQuestionLabel, AppLocalization.localizedBadge("Your Question", sbp))
        assertEquals(sbp.synthesizedLabel, AppLocalization.localizedBadge("Chatur-Vidya Synthesis", sbp))
    }
}
