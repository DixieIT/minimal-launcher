package com.dixieit.minimallauncher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dixieit.minimallauncher.R
import com.dixieit.minimallauncher.data.CalendarEvent
import com.dixieit.minimallauncher.data.CalendarRepository
import com.dixieit.minimallauncher.media.MediaNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val Dim = Color.White.copy(alpha = 0.7f)

/** Prossimo evento del calendario e controlli della musica, sotto l'orologio. */
@Composable
fun GlanceWidgets(modifier: Modifier = Modifier) {
    val resumeTick = rememberResumeTick()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CalendarWidget(resumeTick)
        MusicWidget(resumeTick)
    }
}

/** Contatore che aumenta ogni volta che il launcher torna in primo piano. */
@Composable
private fun rememberResumeTick(): Int {
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return tick
}

// ---------------------------------------------------------------- Calendario

@Composable
private fun CalendarWidget(resumeTick: Int) {
    val context = LocalContext.current
    var event by remember { mutableStateOf<CalendarEvent?>(null) }

    LaunchedEffect(resumeTick) {
        while (true) {
            event = withContext(Dispatchers.IO) { CalendarRepository.nextEvent(context) }
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val current = event ?: return
    Text(
        text = "${whenLabel(context, current)}  ·  ${current.title}",
        color = Dim,
        fontSize = 14.sp,
        fontWeight = FontWeight.Light,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { runCatching { context.startActivity(CalendarRepository.openIntent(current)) } }
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

private fun whenLabel(context: Context, event: CalendarEvent): String {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    // Gli eventi "tutto il giorno" sono salvati a mezzanotte UTC
    val day = Instant.ofEpochMilli(event.begin).atZone(if (event.allDay) ZoneOffset.UTC else zone).toLocalDate()
    val now = System.currentTimeMillis()
    val dayLabel = when {
        !day.isAfter(today) -> context.getString(R.string.today)
        day == today.plusDays(1) -> context.getString(R.string.tomorrow)
        else -> day.format(DateTimeFormatter.ofPattern("EEE d"))
    }
    if (event.allDay) return dayLabel
    if (event.begin <= now) return context.getString(R.string.now)
    val pattern = if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    val time = Instant.ofEpochMilli(event.begin).atZone(zone).format(DateTimeFormatter.ofPattern(pattern))
    return if (day == today) time else "$dayLabel $time"
}

// ---------------------------------------------------------------- Musica

@Composable
private fun MusicWidget(resumeTick: Int) {
    val context = LocalContext.current
    val listener = remember { ComponentName(context, MediaNotificationListener::class.java) }
    val granted = remember(resumeTick) {
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
    }

    if (!granted) {
        Text(
            text = stringResource(R.string.enable_music_widget),
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 12.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        return
    }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var metadata by remember { mutableStateOf<MediaMetadata?>(null) }
    var playback by remember { mutableStateOf<PlaybackState?>(null) }

    DisposableEffect(resumeTick) {
        val manager = context.getSystemService(MediaSessionManager::class.java)
        val handler = Handler(Looper.getMainLooper())
        val callback = object : MediaController.Callback() {
            override fun onMetadataChanged(m: MediaMetadata?) { metadata = m }
            override fun onPlaybackStateChanged(s: PlaybackState?) { playback = s }
            override fun onSessionDestroyed() {
                controller = null
                metadata = null
                playback = null
            }
        }

        fun pick(sessions: List<MediaController>?) {
            controller?.unregisterCallback(callback)
            // Preferisce la sessione che sta suonando, altrimenti la più recente
            val chosen = sessions?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions?.firstOrNull()
            controller = chosen
            metadata = chosen?.metadata
            playback = chosen?.playbackState
            chosen?.registerCallback(callback, handler)
        }

        val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { pick(it) }
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsListener, listener, handler)
            pick(manager.getActiveSessions(listener))
        }

        onDispose {
            runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
            controller?.unregisterCallback(callback)
        }
    }

    val active = controller ?: return
    val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: return
    val state = playback?.state ?: PlaybackState.STATE_NONE
    if (state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_ERROR) return
    val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
    val playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
    val controls = active.transportControls

    // Comandi che la sessione dichiara di supportare (es. niente "avanti" nei video brevi o nelle dirette)
    val actions = playback?.actions ?: 0L
    fun supports(action: Long) = actions and action != 0L
    val canPrevious = supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS)
    val canNext = supports(PlaybackState.ACTION_SKIP_TO_NEXT)
    val canToggle = supports(PlaybackState.ACTION_PLAY_PAUSE) ||
        supports(if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    runCatching {
                        active.sessionActivity?.send()
                            ?: context.packageManager.getLaunchIntentForPackage(active.packageName)
                                ?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!artist.isNullOrBlank()) {
                Text(
                    text = artist,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        // Come i widget di sistema: i comandi non supportati non vengono mostrati
        if (canPrevious) MediaButton(PreviousIcon) { controls.skipToPrevious() }
        if (canToggle) {
            MediaButton(if (playing) PauseIcon else PlayIcon, big = true) {
                if (playing) controls.pause() else controls.play()
            }
        }
        if (canNext) MediaButton(NextIcon) { controls.skipToNext() }
    }
}

@Composable
private fun MediaButton(
    icon: ImageVector,
    big: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(if (big) 44.dp else 38.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (enabled) 0.85f else 0.2f),
            modifier = Modifier.size(if (big) 28.dp else 22.dp),
        )
    }
}

private fun icon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes(pathData), fill = SolidColor(Color.White))
        .build()

private val PlayIcon = icon("Play", "M8,5v14l11,-7z")
private val PauseIcon = icon("Pause", "M6,19h4V5H6v14zM14,5v14h4V5h-4z")
private val NextIcon = icon("Next", "M6,18l8.5,-6L6,6v12zM16,6v12h2V6h-2z")
private val PreviousIcon = icon("Previous", "M6,6h2v12H6zM9.5,12l8.5,6V6z")
