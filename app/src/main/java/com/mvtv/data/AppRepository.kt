package com.mvtv.data

import com.mvtv.domain.AppCatalog
import com.mvtv.domain.AppEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The platform's view of installed applications. */
interface PackageSource {
    suspend fun queryAll(): List<AppEntry>

    /** Null when the package is gone or has nothing to launch. */
    suspend fun query(packageName: String): AppEntry?

    /** Emits the name of every package that was added, changed or removed. */
    fun changes(): Flow<String>
}

/** In-memory catalogue kept current by package events; no polling. */
class AppRepository(private val source: PackageSource, private val scope: CoroutineScope) {
    private val state = MutableStateFlow<List<AppEntry>?>(null)
    private val mutex = Mutex()

    /** Null until the first scan finishes. */
    val apps: StateFlow<List<AppEntry>?> = state.asStateFlow()

    fun start() {
        // Subscribe before the first scan so an install during the scan is not lost.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            source.changes().collect { onPackageChanged(it) }
        }
        refresh()
    }

    fun refresh() {
        scope.launch { mutex.withLock { state.value = source.queryAll() } }
    }

    private suspend fun onPackageChanged(packageName: String) = mutex.withLock {
        val current = state.value ?: return@withLock
        state.value = AppCatalog.applyChange(current, packageName, source.query(packageName))
    }
}
