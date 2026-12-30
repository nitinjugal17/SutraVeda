package com.nitinjugal.sutraveda

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.engine.AppLocalization
import com.nitinjugal.sutraveda.engine.LocalAppStrings
import com.nitinjugal.sutraveda.engine.OracleLanguage
import com.nitinjugal.sutraveda.ui.screens.OracleChatScreen
import com.nitinjugal.sutraveda.ui.theme.SutraVedaTheme
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FullUiLocalizationComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun languagePickerToggle_switchesFullUiBetweenEnglishSambalpuriAndHindi() {
        composeRule.setContent {
            var lang by remember { mutableStateOf(OracleLanguage.ENGLISH) }
            var translateUi by remember { mutableStateOf(false) }
            val uiLang = if (translateUi) lang else OracleLanguage.ENGLISH
            val strings = AppLocalization.stringsFor(uiLang)
            CompositionLocalProvider(LocalAppStrings provides strings) {
                SutraVedaTheme(darkTheme = true) {
                    OracleChatScreen(
                        profile = null,
                        summary = null,
                        messages = emptyList(),
                        voiceSettings = VoiceSettings(
                            oracleLanguageId = lang.id,
                            translateAppUi = translateUi
                        ),
                        voiceStatus = VoiceRuntimeStatus(),
                        oracleLanguage = lang,
                        onSelectOracleLanguage = { lang = it },
                        onToggleTranslateAppUi = { translateUi = !translateUi },
                        onSendQuery = {},
                        onStartListening = {},
                        onStopListening = {},
                        onSpeak = { _, _ -> },
                        onStopSpeaking = {},
                        onToggleAutoSpeak = {},
                        onClearChat = {},
                        onLoadSample = {},
                        onOpenProfile = {}
                    )
                }
            }
        }

        // Starts in English (optional translation defaults OFF)
        composeRule.onNodeWithText("SutraVeda Oracle").assertIsDisplayed()

        // Open Language Picker, enable full UI translation, scroll to & pick Sambalpuri
        composeRule.onNodeWithTag("oracle_language_button").performClick()
        composeRule.onNodeWithTag("dialog_switch_translate_ui").performClick()
        composeRule.onNodeWithTag("language_picker_list")
            .performScrollToNode(hasTestTag("select_lang_or_sbp"))
        composeRule.onNodeWithTag("select_lang_or_sbp").performClick()

        // Header converts to consistent Sambalpuri name
        composeRule.onNodeWithText("ସୂତ୍ରବେଦ ବାଟଦେଖା").assertIsDisplayed()

        // Re-open picker and switch to Hindi
        composeRule.onNodeWithTag("oracle_language_button").performClick()
        composeRule.onNodeWithTag("language_picker_list")
            .performScrollToNode(hasTestTag("select_lang_hi"))
        composeRule.onNodeWithTag("select_lang_hi").performClick()
        composeRule.onNodeWithText("सूत्रवेद मार्गदर्शक").assertIsDisplayed()

        // Toggle OFF -> UI cleanly reverts to English while Oracle stays Hindi
        composeRule.onNodeWithTag("oracle_language_button").performClick()
        composeRule.onNodeWithTag("language_picker_list")
            .performScrollToNode(hasTestTag("dialog_switch_translate_ui"))
        composeRule.onNodeWithTag("dialog_switch_translate_ui").performClick()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithText("SutraVeda Oracle").assertIsDisplayed()
    }
}
