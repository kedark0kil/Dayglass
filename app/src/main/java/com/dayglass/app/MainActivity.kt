package com.dayglass.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.preferences.UserPreferences
import com.dayglass.app.notifications.AlarmSoundPlayer
import com.dayglass.app.ui.DayglassViewModelFactory
import com.dayglass.app.ui.navigation.DayglassAppRoot
import com.dayglass.app.ui.theme.DayglassTheme
import com.dayglass.app.widget.DayglassWidgetProvider

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        AlarmSoundPlayer.stop()
    }

    override fun onStop() {
        super.onStop()
        DayglassWidgetProvider.requestUpdate(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DayglassApplication
        val factory = DayglassViewModelFactory(app)

        setContent {
            val prefs by app.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            DayglassTheme(themeMode = prefs.themeMode, uiStyle = prefs.uiStyle) {
                DayglassAppRoot(factory = factory)
            }
        }
    }
}
