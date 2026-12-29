package com.nitinjugal.sutraveda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nitinjugal.sutraveda.ui.SutraVedaApp
import com.nitinjugal.sutraveda.ui.SutraViewModel
import com.nitinjugal.sutraveda.ui.theme.SutraVedaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SutraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.voiceSettings.collectAsStateWithLifecycle()
            SutraVedaTheme(darkTheme = settings.darkTheme) {
                SutraVedaApp(viewModel = viewModel)
            }
        }
    }
}
