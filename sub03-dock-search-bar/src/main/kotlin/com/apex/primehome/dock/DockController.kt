package com.apex.primehome.dock

import java.util.ArrayDeque
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stateful controller managing DockSnapshot, active page switching, and bounded undo/redo.
 */
class DockController(
    initialSnapshot: DockSnapshot = DockSnapshot(),
    private val maxHistory: Int = 15
) {
    private val undoStack = ArrayDeque<DockSnapshot>(maxHistory)
    private val redoStack = ArrayDeque<DockSnapshot>(maxHistory)

    private val _snapshot = MutableStateFlow(initialSnapshot)
    val snapshot: StateFlow<DockSnapshot> = _snapshot.asStateFlow()

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun setActivePage(pageIndex: Int) {
        val cur = _snapshot.value
        _snapshot.value = cur.copy(activePage = DockManager.clampPage(pageIndex, cur.config.pageCount))
    }

    fun placeOrSwap(item: DockItem, targetPage: Int, targetSlot: Int): Boolean {
        val cur = _snapshot.value
        if (cur.config.lockDock) return false
        val next = DockManager.placeOrSwap(cur, item, targetPage, targetSlot)
        if (next == cur) return false
        recordUndo(cur)
        _snapshot.value = next
        return true
    }

    fun removeItem(itemId: String): Boolean {
        val cur = _snapshot.value
        if (cur.config.lockDock) return false
        val next = DockManager.removeItem(cur, itemId)
        if (next == cur) return false
        recordUndo(cur)
        _snapshot.value = next
        return true
    }

    fun resizeColumns(newColumns: Int): DockSnapshot {
        val cur = _snapshot.value
        val next = DockManager.resizeColumns(cur, newColumns)
        if (next != cur) {
            recordUndo(cur)
            _snapshot.value = next
        }
        return _snapshot.value
    }

    fun updateConfig(transform: (DockConfig) -> DockConfig): DockConfig {
        val cur = _snapshot.value
        val nextCfg = transform(cur.config)
        recordUndo(cur)
        _snapshot.value = cur.copy(
            config = nextCfg,
            activePage = DockManager.clampPage(cur.activePage, nextCfg.pageCount)
        )
        return nextCfg
    }

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.addLast(_snapshot.value)
        _snapshot.value = undoStack.removeLast()
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.addLast(_snapshot.value)
        _snapshot.value = redoStack.removeLast()
        return true
    }

    private fun recordUndo(prev: DockSnapshot) {
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(prev)
        redoStack.clear()
    }
}
