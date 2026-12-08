package com.creatordesk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.creatordesk.app.data.ThemeMode
import com.creatordesk.app.ui.CreatorDeskRoot
import com.creatordesk.app.ui.theme.CreatorDeskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = (application as CreatorDeskApp).container.settings
        setContent {
            val settings by settingsStore.state.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CreatorDeskTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CreatorDeskRoot()
                }
            }
        }
    }
}
