package com.glasstv.launcher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val repository = AppRepository(application)
    private val store = LayoutStore(application)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    val recentApps: StateFlow<List<AppEntry>> =
        combine(_apps, store.recents) { apps, keys ->
            val byKey = apps.associateBy { it.key }
            keys.mapNotNull { byKey[it] }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _glass = MutableStateFlow(1f)
    val glassIntensity: StateFlow<Float> = _glass.asStateFlow()

    private val _isDefault = MutableStateFlow(false)
    val isDefaultHome: StateFlow<Boolean> = _isDefault.asStateFlow()

    private val _iconEpoch = MutableStateFlow(0)
    val iconEpoch: StateFlow<Int> = _iconEpoch.asStateFlow()

    private val _homeSignal = MutableStateFlow(0)
    val homeSignal: StateFlow<Int> = _homeSignal.asStateFlow()

    private var refreshJob: Job? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            intent.data?.schemeSpecificPart?.let { repository.invalidate(it) }
            _iconEpoch.value = _iconEpoch.value + 1
            refresh()
        }
    }

    init {
        viewModelScope.launch { _glass.value = store.glass.first() }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            application,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        refresh()
        refreshDefaultState()
    }

    /** Re-reads installed apps; keeps the user's saved order, new apps go to the end. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val installed = withContext(Dispatchers.IO) { repository.loadApps() }
            val baseOrder: List<String> =
                if (_apps.value.isNotEmpty()) _apps.value.map { it.key } else store.order.first()
            _apps.value = applyOrder(installed, baseOrder)
        }
    }

    private fun applyOrder(installed: List<AppEntry>, order: List<String>): List<AppEntry> {
        val byKey = installed.associateBy { it.key }
        val ordered = order.mapNotNull { byKey[it] }
        val known = ordered.mapTo(HashSet()) { it.key }
        val rest = installed.filter { it.key !in known }
        return ordered + rest
    }

    fun refreshDefaultState() {
        _isDefault.value = repository.isDefaultHome()
    }

    fun onHomePressed() {
        _homeSignal.value = _homeSignal.value + 1
    }

    /** Live move while dragging (not saved until [commitOrder]). */
    fun moveApp(fromKey: String, toKey: String) {
        val list = _apps.value.toMutableList()
        val from = list.indexOfFirst { it.key == fromKey }
        val to = list.indexOfFirst { it.key == toKey }
        if (from < 0 || to < 0 || from == to) return
        list.add(to, list.removeAt(from))
        _apps.value = list
    }

    fun commitOrder() {
        val keys = _apps.value.map { it.key }
        viewModelScope.launch { store.saveOrder(keys) }
    }

    fun resetLayout() {
        viewModelScope.launch {
            store.saveOrder(emptyList())
            _apps.value = _apps.value.sortedBy { it.label.lowercase() }
        }
    }

    fun recordLaunch(app: AppEntry) {
        viewModelScope.launch { store.pushRecent(app.key) }
    }

    fun setGlassIntensity(value: Float) {
        _glass.value = value
    }

    fun saveGlassIntensity() {
        val value = _glass.value
        viewModelScope.launch { store.saveGlass(value) }
    }

    override fun onCleared() {
        try {
            getApplication<Application>().unregisterReceiver(packageReceiver)
        } catch (e: Exception) {
            // already unregistered
        }
        super.onCleared()
    }
}
