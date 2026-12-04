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

const val MAX_FAVORITES = 6

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val favoritesStore = FavoritesStore(application)
    private val launcherApps = application.getSystemService(LauncherApps::class.java)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _favoriteKeys = MutableStateFlow(favoritesStore.load() ?: emptyList())
    val favoriteKeys: StateFlow<List<String>> = _favoriteKeys.asStateFlow()

    /** true quando il cassetto con ricerca e lista completa è aperto (swipe verso l'alto). */
    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

    /** true quando in home si scorre la lista completa (scelta una lettera dalla sidebar). */
    private val _browsing = MutableStateFlow(false)
    val browsing: StateFlow<Boolean> = _browsing.asStateFlow()

    /** true mentre si riordinano i preferiti (pressione prolungata su un'area vuota della home). */
    private val _reordering = MutableStateFlow(false)
    val reordering: StateFlow<Boolean> = _reordering.asStateFlow()

    /** Testo digitato nella barra di ricerca del cassetto. */
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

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
        }
    }

    fun openDrawer() {
        _drawerOpen.value = true
    }

    fun startReordering() {
        _browsing.value = false
        _reordering.value = true
    }

    fun stopReordering() {
        _reordering.value = false
    }

    /** Scambia di posto due preferiti (usato mentre se ne trascina uno). */
    fun swapFavorites(keyA: String, keyB: String) {
        val list = _favoriteKeys.value.toMutableList()
        val a = list.indexOf(keyA)
        val b = list.indexOf(keyB)
        if (a < 0 || b < 0) return
        list[a] = keyB
        list[b] = keyA
        _favoriteKeys.value = list
        favoritesStore.save(list)
    }

    fun startBrowsing() {
        _browsing.value = true
    }

    /** Chiude il cassetto, azzera la ricerca e torna ai preferiti. */
    fun goHome() {
        _drawerOpen.value = false
        _browsing.value = false
        _reordering.value = false
        _query.value = ""
    }

    fun setQuery(text: String) {
        _query.value = text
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
        goHome()
    }

    fun openAppInfo(app: AppInfo) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
        goHome()
    }

    override fun onCleared() {
        launcherApps.unregisterCallback(packageCallback)
        super.onCleared()
    }

    companion object {
        /** Voci della barra laterale: stella dei preferiti, iniziali presenti e "#" in fondo. */
        fun sidebarEntries(apps: List<AppInfo>): List<String> {
            val initials = apps.map { it.initial }.distinct()
            val letters = initials.filter { it != OTHER }.sorted()
            return buildList {
                add(STAR)
                addAll(letters)
                if (OTHER in initials) add(OTHER)
            }
        }

        /** App che corrispondono alla ricerca: prima quelle il cui nome inizia col testo. */
        fun search(apps: List<AppInfo>, query: String): List<AppInfo> {
            val q = AppInfo.normalize(query)
            if (q.isEmpty()) return apps
            val (prefix, other) = apps
                .filter { app -> app.searchKey.contains(q) }
                .partition { app -> app.searchKey.startsWith(q) || app.searchKey.split(' ').any { it.startsWith(q) } }
            return prefix + other
        }
    }
}
