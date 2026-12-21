package com.apex.primehome.desktop

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface DesktopEvent {
    data object DesktopLockedBlocked : DesktopEvent
    data class FolderMergeRequested(val draggedItem: DesktopItem, val targetItem: DesktopItem) : DesktopEvent
    data class EdgeAutoScrollTriggered(val direction: EdgeScrollDirection) : DesktopEvent
}

class DesktopEngine(
    initialSnapshot: DesktopSnapshot = DesktopSnapshot(),
    val dragController: DragDropController = DragDropController()
) {
    private val _snapshot = MutableStateFlow(initialSnapshot)
    val snapshot: StateFlow<DesktopSnapshot> = _snapshot.asStateFlow()

    private val _events = MutableSharedFlow<DesktopEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<DesktopEvent> = _events.asSharedFlow()

    fun updateConfig(transform: (GridConfig) -> GridConfig) {
        val current = _snapshot.value
        _snapshot.value = current.copy(config = transform(current.config))
    }

    fun addItem(item: DesktopItem): Boolean {
        val current = _snapshot.value
        if (current.config.lockDesktop) {
            _events.tryEmit(DesktopEvent.DesktopLockedBlocked)
            return false
        }
        val grid = OccupancyGrid(
            columns = current.config.columns,
            rows = current.config.rows,
            subgridEnabled = current.config.subgridEnabled,
            allowWidgetOverlap = current.config.allowWidgetOverlap
        )
        val pageItems = current.items.filter { it.pageId == item.pageId }
        val resolvedCell = if (grid.canPlace(item.type, item.cell, pageItems)) {
            item.cell
        } else {
            grid.findNearestVacantCell(
                itemType = item.type,
                preferredX = item.cell.cellX,
                preferredY = item.cell.cellY,
                spanX = item.cell.spanX,
                spanY = item.cell.spanY,
                pageItems = pageItems
            ) ?: return false
        }
        dragController.pushUndoSnapshot(current)
        _snapshot.value = current.copy(items = current.items + item.copy(cell = resolvedCell))
        return true
    }

    fun resizeItem(
        itemId: String,
        handle: ResizeHandle,
        deltaSpanX: Int,
        deltaSpanY: Int
    ): Boolean {
        val current = _snapshot.value
        if (current.config.lockDesktop) {
            _events.tryEmit(DesktopEvent.DesktopLockedBlocked)
            return false
        }
        val target = current.items.find { it.id == itemId } ?: return false
        val pageItems = current.items.filter { it.pageId == target.pageId }
        val resized = ResizeSnapHelper.computeResizedCell(
            item = target,
            handle = handle,
            deltaSpanX = deltaSpanX,
            deltaSpanY = deltaSpanY,
            config = current.config,
            pageItems = pageItems
        ) ?: return false
        dragController.pushUndoSnapshot(current)
        _snapshot.value = current.copy(
            items = current.items.map { if (it.id == itemId) it.copy(cell = resized) else it }
        )
        return true
    }

    fun removeItem(itemId: String): Boolean {
        val current = _snapshot.value
        if (current.config.lockDesktop) {
            _events.tryEmit(DesktopEvent.DesktopLockedBlocked)
            return false
        }
        if (current.items.none { it.id == itemId }) return false
        dragController.pushUndoSnapshot(current)
        _snapshot.value = current.copy(items = current.items.filterNot { it.id == itemId })
        return true
    }

    fun addPage(): DesktopPage {
        val current = _snapshot.value
        val nextPages = PageManager.addPage(current.pages)
        dragController.pushUndoSnapshot(current)
        _snapshot.value = current.copy(pages = nextPages)
        return nextPages.last()
    }

    fun removePage(pageId: String, allowNonEmpty: Boolean = false): Boolean {
        val current = _snapshot.value
        if (current.config.lockDesktop) {
            _events.tryEmit(DesktopEvent.DesktopLockedBlocked)
            return false
        }
        val result = PageManager.removePage(current.pages, current.items, pageId, allowNonEmpty) ?: return false
        dragController.pushUndoSnapshot(current)
        _snapshot.value = current.copy(pages = result.first, items = result.second)
        return true
    }

    fun beginDrag(itemId: String): DragActionResult {
        val res = dragController.beginDrag(_snapshot.value, itemId)
        if (res is DragActionResult.IgnoredLocked) _events.tryEmit(DesktopEvent.DesktopLockedBlocked)
        return res
    }

    fun updateDragHover(pageId: String, targetCell: CellSpec): DragActionResult =
        dragController.updateDragHover(_snapshot.value, pageId, targetCell)

    fun evaluateEdgeScroll(normalizedX: Float, nowMs: Long): EdgeScrollDirection {
        val dir = dragController.evaluateEdgeScroll(normalizedX, nowMs)
        if (dir != EdgeScrollDirection.NONE) {
            _events.tryEmit(DesktopEvent.EdgeAutoScrollTriggered(dir))
        }
        return dir
    }

    fun commitDrop(): DragActionResult {
        val res = dragController.commitDrop(_snapshot.value)
        when (res) {
            is DragActionResult.CommittedMove -> _snapshot.value = res.snapshot
            is DragActionResult.CommittedFolderMerge -> {
                _snapshot.value = res.snapshot
                _events.tryEmit(DesktopEvent.FolderMergeRequested(res.draggedItem, res.targetItem))
            }
            else -> Unit
        }
        return res
    }

    fun undo(): Boolean {
        val prev = dragController.undo(_snapshot.value) ?: return false
        _snapshot.value = prev
        return true
    }

    fun redo(): Boolean {
        val next = dragController.redo(_snapshot.value) ?: return false
        _snapshot.value = next
        return true
    }
}
