package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PreferencesStore
import com.example.data.ThemePreference
import com.example.ui.screens.BoutiqAppShell
import com.example.ui.theme.BoutiqTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencesStore = PreferencesStore(applicationContext)
        setContent {
            val themePref by preferencesStore.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.SYSTEM
            )
            val scope = rememberCoroutineScope()
            val darkTheme = when (themePref) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            BoutiqTheme(darkTheme = darkTheme) {
                BoutiqAppShell(
                    preferencesStore = preferencesStore,
                    themePreference = themePref,
                    onChangeTheme = { pref ->
                        scope.launch { preferencesStore.setThemePreference(pref) }
                    }
                )
            }
        }
    }
}
