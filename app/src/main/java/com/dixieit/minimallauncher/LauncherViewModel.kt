package com.dixieit.minimallauncher

import android.app.Application
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dixieit.minimallauncher.data.AppInfo
import com.dixieit.minimallauncher.data.AppRepository
import com.dixieit.minimallauncher.data.FavoritesStore
import com.dixieit.minimallauncher.data.OTHER
import com.dixieit.minimallauncher.data.STAR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MAX_FAVORITES = 5

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val favoritesStore = FavoritesStore(application)
    private val launcherApps = application.getSystemService(LauncherApps::class.java)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _favoriteKeys = MutableStateFlow(favoritesStore.load() ?: emptyList())
    val favoriteKeys: StateFlow<List<String>> = _favoriteKeys.asStateFlow()

    /** Voce attiva della barra laterale: "☆" oppure una lettera. */
    private val _selection = MutableStateFlow(STAR)
    val selection: StateFlow<String> = _selection.asStateFlow()

    private var loadJob: Job? = null

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = reload()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = reload()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = reload()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = reload()
    }

    init {
        launcherApps.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
        reload()
    }

    fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val list = withContext(Dispatchers.Default) { repository.loadApps() }
            _apps.value = list
            if (favoritesStore.load() == null) {
                _favoriteKeys.value = withContext(Dispatchers.Default) {
                    repository.defaultFavorites(list, MAX_FAVORITES)
                }
            }
            // Se la lettera selezionata non esiste più (app disinstallata) torna ai preferiti
            val current = _selection.value
            if (current != STAR && list.none { it.initial == current }) _selection.value = STAR
        }
    }

    fun select(entry: String) {
        _selection.value = entry
    }

    fun showFavorites() {
        _selection.value = STAR
    }

    fun toggleFavorite(app: AppInfo) {
        val current = _favoriteKeys.value
        val updated = if (app.key in current) {
            current - app.key
        } else {
            if (current.size >= MAX_FAVORITES) {
                Toast.makeText(getApplication(), R.string.favorites_full, Toast.LENGTH_SHORT).show()
                return
            }
            current + app.key
        }
        _favoriteKeys.value = updated
        favoritesStore.save(updated)
    }

    fun launch(app: AppInfo) {
        try {
            launcherApps.startMainActivity(app.component, app.user, null, null)
        } catch (e: Exception) {
            Toast.makeText(getApplication(), R.string.launch_failed, Toast.LENGTH_SHORT).show()
        }
        showFavorites()
    }

    fun openAppInfo(app: AppInfo) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
        showFavorites()
    }

    override fun onCleared() {
        launcherApps.unregisterCallback(packageCallback)
        super.onCleared()
    }

    companion object {
        /** Voci della barra laterale: stella + iniziali presenti, con "#" in fondo. */
        fun sidebarEntries(apps: List<AppInfo>): List<String> {
            val initials = apps.map { it.initial }.distinct()
            val letters = initials.filter { it != OTHER }.sorted()
            return buildList {
                add(STAR)
                addAll(letters)
                if (OTHER in initials) add(OTHER)
            }
        }
    }
}
