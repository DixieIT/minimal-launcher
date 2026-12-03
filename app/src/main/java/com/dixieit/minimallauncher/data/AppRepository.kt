package com.dixieit.minimallauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val iconSizePx = (48 * context.resources.displayMetrics.density).toInt()

    /** Tutte le app avviabili (profilo personale e di lavoro), in ordine alfabetico. */
    fun loadApps(): List<AppInfo> {
        val profiles = runCatching { launcherApps.profiles }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(Process.myUserHandle())

        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }

        return profiles
            .flatMap { user -> runCatching { launcherApps.getActivityList(null, user) }.getOrDefault(emptyList()) }
            .filter { it.componentName.packageName != context.packageName }
            .mapNotNull { info ->
                runCatching {
                    val (bitmap, isMono) = IconRenderer.render(info.getIcon(0), iconSizePx)
                    AppInfo(
                        label = info.label?.toString()?.trim().orEmpty().ifEmpty { info.componentName.packageName },
                        component = info.componentName,
                        user = info.user,
                        icon = bitmap.asImageBitmap(),
                        isMonochromeLayer = isMono,
                    )
                }.getOrNull()
            }
            .sortedWith(compareBy(collator) { it.label })
    }

    /**
     * Preferiti di partenza quando l'utente non ne ha ancora scelti:
     * telefono, messaggi, fotocamera, browser, impostazioni; poi riempie in ordine alfabetico.
     */
    fun defaultFavorites(apps: List<AppInfo>, max: Int): List<String> {
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(Settings.ACTION_SETTINGS),
        )
        val pm = context.packageManager
        val me = Process.myUserHandle()
        val result = LinkedHashSet<String>()

        for (intent in intents) {
            val pkg = runCatching {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull() ?: continue
            apps.firstOrNull { it.component.packageName == pkg && it.user == me }?.let { result += it.key }
            if (result.size >= max) break
        }
        for (app in apps) {
            if (result.size >= max) break
            result += app.key
        }
        return result.toList()
    }
}
