package com.dixieit.minimallauncher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat

data class CalendarEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
)

/** Legge dal calendario di sistema il prossimo evento (in corso o in arrivo). */
object CalendarRepository {

    private const val HOUR = 60 * 60 * 1000L
    private const val LOOKAHEAD = 48 * HOUR

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Prossimo evento con orario nelle prossime 48 ore; se non ce ne sono,
     * il primo evento "tutto il giorno" in corso o in arrivo.
     */
    fun nextEvent(context: Context): CalendarEvent? {
        if (!hasPermission(context)) return null
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now - 24 * HOUR)
            ContentUris.appendId(it, now + LOOKAHEAD)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        val events = runCatching {
            context.contentResolver.query(
                uri,
                projection,
                "${CalendarContract.Instances.END} > ? AND ${CalendarContract.Instances.VISIBLE} = 1",
                arrayOf(now.toString()),
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            CalendarEvent(
                                id = c.getLong(0),
                                title = c.getString(1)?.trim().orEmpty(),
                                begin = c.getLong(2),
                                end = c.getLong(3),
                                allDay = c.getInt(4) == 1,
                            )
                        )
                    }
                }
            }
        }.getOrNull().orEmpty().filter { it.title.isNotEmpty() }

        return events.firstOrNull { !it.allDay } ?: events.firstOrNull()
    }

    fun openIntent(event: CalendarEvent): Intent =
        Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
