package app.wisecloud.livetranslate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.wisecloud.livetranslate.ui.LiveTranslatorTheme
import app.wisecloud.livetranslate.ui.MainScreen
import app.wisecloud.livetranslate.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LiveTranslateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(applicationContext)
        setContent {
            LiveTranslatorTheme {
                val state by viewModel.state.collectAsState()
                var showSettings by remember { mutableStateOf(false) }
                if (showSettings) {
                    SettingsScreen(
                        settings = settings,
                        uiLang = state.uiLang,
                        onBack = { showSettings = false },
                        onSaved = { viewModel.refreshKeyState() }
                    )
                } else {
                    MainScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    override fun onPause() {
        // v1: the live session stops when the app leaves the foreground.
        // (Background translation is a v2 item — foreground service.)
        if (viewModel.state.value.isListening) viewModel.stopSession()
        super.onPause()
    }
}
