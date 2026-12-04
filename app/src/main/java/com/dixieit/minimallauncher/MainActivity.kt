package com.dixieit.minimallauncher

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.dixieit.minimallauncher.data.CalendarRepository
import com.dixieit.minimallauncher.ui.LauncherScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        requestCalendarPermission()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LauncherScreen(viewModel)
            }
        }
    }

    private val calendarPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Chiede una volta l'accesso al calendario, per il widget del prossimo evento. */
    private fun requestCalendarPermission() {
        val prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        if (CalendarRepository.hasPermission(this) || prefs.getBoolean("calendar_asked", false)) return
        prefs.edit().putBoolean("calendar_asked", true).apply()
        calendarPermission.launch(Manifest.permission.READ_CALENDAR)
    }

    /** Premere Home mentre il launcher è già aperto (singleTask) chiude il cassetto e torna ai preferiti. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.goHome()
    }

    override fun onStop() {
        super.onStop()
        viewModel.goHome()
    }
}
