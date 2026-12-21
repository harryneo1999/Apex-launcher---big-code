package com.apex.primehome.shell

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface HostLifecycleBridge {
    fun startHostListening()
    fun stopHostListening()
    fun registerReceivers()
    fun unregisterReceivers()
}

/**
 * Coordinates Activity lifecycle transitions with widget host and package/icon-pack receivers.
 */
class LauncherCoordinator(
    private val lifecycleBridge: HostLifecycleBridge,
    private val releaseMetadata: ReleaseMetadata
) {
    private val _isStarted = MutableStateFlow(false)
    val isStarted: StateFlow<Boolean> = _isStarted.asStateFlow()

    private val _isResumed = MutableStateFlow(false)
    val isResumed: StateFlow<Boolean> = _isResumed.asStateFlow()

    private val _catalogRevision = MutableStateFlow(0)
    val catalogRevision: StateFlow<Int> = _catalogRevision.asStateFlow()

    fun onStart() {
        if (_isStarted.value) return
        runCatching { lifecycleBridge.registerReceivers() }
        _isStarted.value = true
    }

    fun onResume() {
        if (!_isStarted.value) onStart()
        if (_isResumed.value) return
        runCatching { lifecycleBridge.startHostListening() }
        _isResumed.value = true
    }

    fun onPause() {
        if (!_isResumed.value) return
        runCatching { lifecycleBridge.stopHostListening() }
        _isResumed.value = false
    }

    fun onStop() {
        if (!_isStarted.value) return
        if (_isResumed.value) onPause()
        runCatching { lifecycleBridge.unregisterReceivers() }
        _isStarted.value = false
    }

    fun recordCatalogChange() {
        _catalogRevision.value = _catalogRevision.value + 1
    }

    fun snapshotDiagnostics(
        sectionCounts: Map<String, Int>,
        notes: List<String> = emptyList()
    ): DiagnosticSnapshot = DiagnosticSnapshot(
        capturedAtMs = System.currentTimeMillis(),
        release = releaseMetadata,
        hostListening = _isResumed.value,
        sectionKeys = sectionCounts,
        notes = notes + "catalogRevision=${_catalogRevision.value}"
    )
}
