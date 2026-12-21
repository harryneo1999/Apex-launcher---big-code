package com.apex.primehome.desktop

import java.util.ArrayDeque

sealed interface DragState {
    data object Idle : DragState
    data class Dragging(
        val item: DesktopItem,
        val originPageId: String,
        val originCell: CellSpec,
        val currentPreview: DropPreview?,
        val edgeHoverDirection: Int = 0,
        val edgeHoverStartMs: Long = 0L
    ) : DragState
}

enum class EdgeScrollDirection {
    LEFT,
    RIGHT,
    NONE
}

sealed interface DragActionResult {
    data object IgnoredLocked : DragActionResult
    data class PreviewUpdated(val preview: DropPreview) : DragActionResult
    data class CommittedMove(val snapshot: DesktopSnapshot) : DragActionResult
    data class CommittedFolderMerge(
        val snapshot: DesktopSnapshot,
        val draggedItem: DesktopItem,
        val targetItem: DesktopItem
    ) : DragActionResult
    data class Reverted(val snapshot: DesktopSnapshot) : DragActionResult
}

class DragDropController(
    private val maxUndoDepth: Int = 20,
    val edgeScrollDwellMs: Long = 550L
) {
    private val undoStack = ArrayDeque<DesktopSnapshot>(maxUndoDepth)
    private val redoStack = ArrayDeque<DesktopSnapshot>(maxUndoDepth)

    var dragState: DragState = DragState.Idle
        private set

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun pushUndoSnapshot(snapshot: DesktopSnapshot) {
        if (undoStack.size >= maxUndoDepth) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    fun undo(current: DesktopSnapshot): DesktopSnapshot? {
        if (undoStack.isEmpty()) return null
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        dragState = DragState.Idle
        return previous
    }

    fun redo(current: DesktopSnapshot): DesktopSnapshot? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        dragState = DragState.Idle
        return next
    }

    fun beginDrag(snapshot: DesktopSnapshot, itemId: String): DragActionResult {
        if (snapshot.config.lockDesktop) return DragActionResult.IgnoredLocked
        val item = snapshot.items.find { it.id == itemId } ?: return DragActionResult.Reverted(snapshot)
        if (item.locked) return DragActionResult.IgnoredLocked

        val initialPreview = DropPreview(
            pageId = item.pageId,
            targetCell = item.cell,
            status = DropPreviewStatus.VALID
        )
        dragState = DragState.Dragging(
            item = item,
            originPageId = item.pageId,
            originCell = item.cell,
            currentPreview = initialPreview
        )
        return DragActionResult.PreviewUpdated(initialPreview)
    }

    fun updateDragHover(
        snapshot: DesktopSnapshot,
        targetPageId: String,
        rawTargetCell: CellSpec
    ): DragActionResult {
        val state = dragState as? DragState.Dragging ?: return DragActionResult.Reverted(snapshot)
        val grid = OccupancyGrid(
            columns = snapshot.config.columns,
            rows = snapshot.config.rows,
            subgridEnabled = snapshot.config.subgridEnabled,
            allowWidgetOverlap = snapshot.config.allowWidgetOverlap
        )
        val clamped = grid.clampToBounds(rawTargetCell)
        val pageItems = snapshot.items.filter { it.pageId == targetPageId }

        val mergeTarget = grid.findFolderMergeTarget(state.item.type, clamped, pageItems, ignoreItemId = state.item.id)
        val preview = when {
            mergeTarget != null -> DropPreview(
                pageId = targetPageId,
                targetCell = mergeTarget.cell,
                status = DropPreviewStatus.FOLDER_MERGE,
                mergeTargetItemId = mergeTarget.id
            )
            grid.canPlace(state.item.type, clamped, pageItems, ignoreItemId = state.item.id) -> DropPreview(
                pageId = targetPageId,
                targetCell = clamped,
                status = DropPreviewStatus.VALID
            )
            grid.computePushReorder(state.item, clamped, pageItems) != null -> DropPreview(
                pageId = targetPageId,
                targetCell = clamped,
                status = DropPreviewStatus.PUSH_REORDER
            )
            else -> DropPreview(
                pageId = targetPageId,
                targetCell = clamped,
                status = DropPreviewStatus.BLOCKED
            )
        }

        dragState = state.copy(currentPreview = preview)
        return DragActionResult.PreviewUpdated(preview)
    }

    fun evaluateEdgeScroll(
        normalizedX: Float,
        nowMs: Long,
        edgeZoneFraction: Float = 0.10f
    ): EdgeScrollDirection {
        val state = dragState as? DragState.Dragging ?: return EdgeScrollDirection.NONE
        val dir = when {
            normalizedX <= edgeZoneFraction -> -1
            normalizedX >= 1f - edgeZoneFraction -> 1
            else -> 0
        }
        if (dir == 0) {
            if (state.edgeHoverDirection != 0) {
                dragState = state.copy(edgeHoverDirection = 0, edgeHoverStartMs = 0L)
            }
            return EdgeScrollDirection.NONE
        }
        if (state.edgeHoverDirection != dir) {
            dragState = state.copy(edgeHoverDirection = dir, edgeHoverStartMs = nowMs)
            return EdgeScrollDirection.NONE
        }
        if (nowMs - state.edgeHoverStartMs >= edgeScrollDwellMs) {
            dragState = state.copy(edgeHoverStartMs = nowMs)
            return if (dir < 0) EdgeScrollDirection.LEFT else EdgeScrollDirection.RIGHT
        }
        return EdgeScrollDirection.NONE
    }

    fun commitDrop(snapshot: DesktopSnapshot): DragActionResult {
        val state = dragState as? DragState.Dragging ?: return DragActionResult.Reverted(snapshot)
        dragState = DragState.Idle

        val preview = state.currentPreview ?: return DragActionResult.Reverted(snapshot)
        if (preview.status == DropPreviewStatus.BLOCKED) {
            return DragActionResult.Reverted(snapshot)
        }

        val pageItems = snapshot.items.filter { it.pageId == preview.pageId }
        val grid = OccupancyGrid(
            columns = snapshot.config.columns,
            rows = snapshot.config.rows,
            subgridEnabled = snapshot.config.subgridEnabled,
            allowWidgetOverlap = snapshot.config.allowWidgetOverlap
        )

        if (preview.status == DropPreviewStatus.FOLDER_MERGE && preview.mergeTargetItemId != null) {
            val targetItem = snapshot.items.find { it.id == preview.mergeTargetItemId }
                ?: return DragActionResult.Reverted(snapshot)
            pushUndoSnapshot(snapshot)
            val updatedItems = snapshot.items.filterNot { it.id == state.item.id }
            return DragActionResult.CommittedFolderMerge(
                snapshot = snapshot.copy(items = updatedItems),
                draggedItem = state.item,
                targetItem = targetItem
            )
        }

        val pushedMap = if (preview.status == DropPreviewStatus.PUSH_REORDER) {
            grid.computePushReorder(state.item, preview.targetCell, pageItems)
                ?: return DragActionResult.Reverted(snapshot)
        } else emptyMap()

        pushUndoSnapshot(snapshot)
        val updatedItems = snapshot.items.map { item ->
            when {
                item.id == state.item.id -> item.copy(pageId = preview.pageId, cell = preview.targetCell)
                pushedMap.containsKey(item.id) -> item.copy(cell = pushedMap.getValue(item.id))
                else -> item
            }
        }
        return DragActionResult.CommittedMove(snapshot.copy(items = updatedItems))
    }

    fun cancelDrag(snapshot: DesktopSnapshot): DragActionResult {
        dragState = DragState.Idle
        return DragActionResult.Reverted(snapshot)
    }
}
