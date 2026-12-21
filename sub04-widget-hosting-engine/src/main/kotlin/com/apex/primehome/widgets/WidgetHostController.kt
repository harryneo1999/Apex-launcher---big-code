package com.apex.primehome.widgets

import android.appwidget.AppWidgetHost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates hosted AppWidget records, offscreen/lifecycle state transitions,
 * resize commits, ledger tracking, and safe orphan pruning.
 */
class WidgetHostController(
    private val host: AppWidgetHost? = null,
    private val allocator: WidgetIdAllocator = WidgetIdAllocator(host),
    private val recordStore: WidgetRecordStore? = null,
    initialPolicy: WidgetPolicyConfig = WidgetPolicyConfig()
) {
    private val _policy = MutableStateFlow(initialPolicy)
    val policy: StateFlow<WidgetPolicyConfig> = _policy.asStateFlow()

    private val _records = MutableStateFlow(recordStore?.loadRecords().orEmpty())
    val records: StateFlow<List<HostedWidgetRecord>> = _records.asStateFlow()

    private val _ledger = MutableStateFlow(
        (recordStore?.loadAllocatedLedger().orEmpty() + _records.value.map { it.appWidgetId }).toMutableSet()
    )
    val allocatedLedger: Set<Int> get() = _ledger.value.toSet()

    private val _lifecycleState = MutableStateFlow(WidgetHostLifecycleState.IDLE)
    val lifecycleState: StateFlow<WidgetHostLifecycleState> = _lifecycleState.asStateFlow()

    fun setPolicy(config: WidgetPolicyConfig) {
        _policy.value = config
    }

    fun startListening() {
        runCatching { host?.startListening() }
        _lifecycleState.value = WidgetHostLifecycleState.LISTENING
    }

    fun pauseListening() {
        if (_policy.value.pauseUpdatesWhenOffscreen) {
            runCatching { host?.stopListening() }
            _lifecycleState.value = WidgetHostLifecycleState.PAUSED
        }
    }

    fun stopListening() {
        runCatching { host?.stopListening() }
        _lifecycleState.value = WidgetHostLifecycleState.STOPPED
    }

    fun registerWidget(
        instanceId: String,
        providerComponent: String,
        pageId: String,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
        explicitAppWidgetId: Int? = null,
        resizeMode: WidgetResizeMode = WidgetResizeMode.BOTH,
        pendingReconfigure: Boolean = false
    ): HostedWidgetRecord? {
        val current = _records.value
        val pageCount = current.count { it.pageId == pageId }
        if (pageCount >= _policy.value.maxWidgetsPerPage) return null

        val existingIds = current.map { it.appWidgetId }.toSet() + _ledger.value
        val id = explicitAppWidgetId ?: allocator.allocateId(existingIds)
        val record = HostedWidgetRecord(
            instanceId = instanceId,
            appWidgetId = id,
            providerComponent = providerComponent,
            pageId = pageId,
            cellX = cellX,
            cellY = cellY,
            spanX = spanX.coerceAtLeast(1),
            spanY = spanY.coerceAtLeast(1),
            paddingDp = _policy.value.defaultPaddingDp,
            resizeMode = resizeMode,
            pendingReconfigure = pendingReconfigure
        )
        _ledger.value.add(id)
        _records.value = current.filterNot { it.instanceId == instanceId } + record
        persist()
        return record
    }

    fun markReconfigured(instanceId: String): Boolean {
        val current = _records.value
        var changed = false
        _records.value = current.map { rec ->
            if (rec.instanceId == instanceId) {
                changed = true
                rec.copy(pendingReconfigure = false)
            } else rec
        }
        if (changed) persist()
        return changed
    }

    fun applyResizeProposal(proposal: WidgetResizeProposal): Boolean {
        if (!proposal.valid) return false
        val current = _records.value
        var changed = false
        _records.value = current.map { rec ->
            if (rec.instanceId == proposal.instanceId) {
                changed = true
                rec.copy(
                    cellX = proposal.cellX,
                    cellY = proposal.cellY,
                    spanX = proposal.spanX,
                    spanY = proposal.spanY
                )
            } else rec
        }
        if (changed) persist()
        return changed
    }

    fun removeWidget(instanceId: String, deleteHostId: Boolean = true): Boolean {
        val target = _records.value.find { it.instanceId == instanceId } ?: return false
        _records.value = _records.value.filterNot { it.instanceId == instanceId }
        if (deleteHostId) {
            _ledger.value.remove(target.appWidgetId)
            allocator.deleteIds(listOf(target.appWidgetId))
        }
        persist()
        return true
    }

    fun pruneOrphans(allocatedHostIds: Collection<Int> = _ledger.value): Int {
        if (!_policy.value.autoPruneOrphanIds) return 0
        val orphans = allocator.findOrphans(allocatedHostIds, _records.value)
        val deleted = allocator.deleteIds(orphans)
        _ledger.value.removeAll(orphans.toSet())
        persist()
        return deleted
    }

    fun restoreRecords(restored: List<HostedWidgetRecord>) {
        _records.value = restored
        _ledger.value.addAll(restored.map { it.appWidgetId })
        persist()
    }

    private fun persist() {
        recordStore?.saveRecords(_records.value)
        recordStore?.saveAllocatedLedger(_ledger.value)
    }
}
