package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.local.AppPreferences
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.ThemeMode
import com.example.navigation.KasamaAppShell
import com.example.notifications.NotificationChannels
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.KasamaTheme

class MainActivity : ComponentActivity() {
    private var openTodaySignalState by mutableIntStateOf(0)
    private var openTasksSignalState by mutableIntStateOf(0)
    private var openExamsSignalState by mutableIntStateOf(0)
    private var openStudyTimerSignalState by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleIntent(intent)
        ReminderScheduler.rescheduleAllAsync(applicationContext)

        setContent {
            val prefsRepository = remember { AppPreferencesRepository(applicationContext) }
            val prefs by prefsRepository.preferences.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            KasamaTheme(
                darkTheme = darkTheme,
                accent = prefs.accent
            ) {
                KasamaAppShell(
                    openTodaySignal = openTodaySignalState,
                    openTasksSignal = openTasksSignalState,
                    openExamsSignal = openExamsSignalState,
                    openStudyTimerSignal = openStudyTimerSignalState
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.getStringExtra(NotificationChannels.EXTRA_OPEN_TAB)) {
            NotificationChannels.TAB_TODAY -> openTodaySignalState++
            NotificationChannels.TAB_TASKS -> openTasksSignalState++
            NotificationChannels.TAB_EXAMS -> openExamsSignalState++
            NotificationChannels.TAB_STUDY_TIMER -> openStudyTimerSignalState++
        }
    }
}
