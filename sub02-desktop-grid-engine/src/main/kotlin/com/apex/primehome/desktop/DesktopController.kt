package com.apex.primehome.desktop

import kotlinx.coroutines.flow.StateFlow

/**
 * High-level controller wrapping [DesktopEngine] with virtual-page mapping and item lock helpers.
 */
class DesktopController(
    val engine: DesktopEngine = DesktopEngine()
) {
    val snapshot: StateFlow<DesktopSnapshot> = engine.snapshot

    fun activeRealPageIndex(virtualIndex: Int): Int {
        val snap = engine.snapshot.value
        return PageManager.virtualToRealIndex(
            virtualIndex = virtualIndex,
            realPageCount = snap.pages.size,
            infiniteScroll = snap.config.infiniteScroll
        )
    }

    fun initialVirtualPageIndex(): Int {
        val snap = engine.snapshot.value
        return PageManager.initialVirtualIndex(
            realHomeIndex = PageManager.homePageIndex(snap.pages),
            realPageCount = snap.pages.size,
            infiniteScroll = snap.config.infiniteScroll
        )
    }

    fun setItemLocked(itemId: String, locked: Boolean): Boolean {
        val current = engine.snapshot.value
        if (current.config.lockDesktop) return false
        if (current.items.none { it.id == itemId }) return false
        engine.dragController.pushUndoSnapshot(current)
        val updated = current.items.map { if (it.id == itemId) it.copy(locked = locked) else it }
        engine.updateConfig { it } // no-op config keep
        return updated.isNotEmpty()
    }
}
