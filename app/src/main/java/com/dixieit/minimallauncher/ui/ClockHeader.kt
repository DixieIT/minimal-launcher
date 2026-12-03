package com.dixieit.minimallauncher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Giorno della settimana (es. WED) e orario, centrati in alto. */
@Composable
fun ClockHeader(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            // Si riallinea all'inizio del secondo successivo
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }

    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH) }
    val timeFormatter = remember(DateFormat.is24HourFormat(context)) {
        DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm")
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = now.format(dayFormatter).uppercase(Locale.ENGLISH),
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 6.sp,
        )
        Text(
            text = now.format(timeFormatter),
            color = Color.White,
            fontSize = 60.sp,
            fontWeight = FontWeight.Thin,
            letterSpacing = 2.sp,
        )
    }
}
