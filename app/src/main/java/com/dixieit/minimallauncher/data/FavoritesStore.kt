package com.dixieit.minimallauncher.data

import android.content.Context

/** Salva l'elenco ordinato dei preferiti nelle SharedPreferences. */
class FavoritesStore(context: Context) {

    private val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)

    /** null se l'utente non ha mai modificato i preferiti. */
    fun load(): List<String>? {
        if (!prefs.contains(KEY)) return null
        val raw = prefs.getString(KEY, "").orEmpty()
        return raw.split(SEPARATOR).filter { it.isNotBlank() }
    }

    fun save(keys: List<String>) {
        prefs.edit().putString(KEY, keys.joinToString(SEPARATOR)).apply()
    }

    private companion object {
        const val KEY = "favorites"
        const val SEPARATOR = "\n"
    }
}
