package com.apex.primehome.drawer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stateful folder manager supporting creation, auto-naming, multi-page slot placement,
 * drag/reorder, cross-page & cross-folder moves, lock toggles, and persistence hooks.
 */
class FolderController(
    initialFolders: List<FolderRecord> = emptyList(),
    private val store: FolderStore? = null
) {
    private val _folders = MutableStateFlow(
        initialFolders.ifEmpty { store?.loadFolders().orEmpty() }
    )
    val folders: StateFlow<List<FolderRecord>> = _folders.asStateFlow()

    fun createFolderFromEntries(
        folderId: String,
        entries: List<DrawerAppEntry>,
        customTitle: String? = null,
        coverStyle: FolderCoverStyle = FolderCoverStyle.GRID_2X2
    ): FolderRecord {
        val title = customTitle?.takeIf { it.isNotBlank() } ?: AppCategoryClassifier.suggestFolderTitle(entries)
        val items = entries.mapIndexed { idx, entry ->
            FolderItem(
                id = "${folderId}_item_${entry.componentKey.hashCode()}",
                label = entry.label,
                componentKey = entry.componentKey,
                pageIndex = idx / 12,
                slotIndex = idx % 12
            )
        }
        val record = FolderRecord(
            folderId = folderId,
            title = title,
            coverStyle = coverStyle,
            items = items
        )
        upsertFolder(record)
        return record
    }

    fun upsertFolder(record: FolderRecord) {
        _folders.value = _folders.value.filterNot { it.folderId == record.folderId } + record
        store?.saveFolders(_folders.value)
    }

    fun renameFolder(folderId: String, newTitle: String): Boolean {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return false
        var updated = false
        _folders.value = _folders.value.map { folder ->
            if (folder.folderId == folderId) {
                updated = true
                folder.copy(title = trimmed)
            } else folder
        }
        if (updated) store?.saveFolders(_folders.value)
        return updated
    }

    fun setLocked(folderId: String, locked: Boolean): Boolean {
        var updated = false
        _folders.value = _folders.value.map { folder ->
            if (folder.folderId == folderId) {
                updated = true
                folder.copy(locked = locked)
            } else folder
        }
        if (updated) store?.saveFolders(_folders.value)
        return updated
    }

    fun addItem(folderId: String, item: FolderItem): Boolean {
        val target = _folders.value.find { it.folderId == folderId } ?: return false
        if (target.locked) return false
        val perPage = target.itemsPerPage.coerceAtLeast(1)
        val nextItems = (target.items.filterNot { it.componentKey == item.componentKey } + item)
            .mapIndexed { idx, it -> it.copy(pageIndex = idx / perPage, slotIndex = idx % perPage) }
        upsertFolder(target.copy(items = nextItems))
        return true
    }

    fun removeItem(folderId: String, componentKey: String): Boolean {
        val target = _folders.value.find { it.folderId == folderId } ?: return false
        if (target.locked) return false
        val perPage = target.itemsPerPage.coerceAtLeast(1)
        val remaining = target.items
            .filterNot { it.componentKey == componentKey }
            .mapIndexed { idx, it -> it.copy(pageIndex = idx / perPage, slotIndex = idx % perPage) }
        upsertFolder(target.copy(items = remaining))
        return true
    }

    fun reorderItem(folderId: String, fromIndex: Int, toIndex: Int): Boolean {
        val target = _folders.value.find { it.folderId == folderId } ?: return false
        if (target.locked) return false
        if (fromIndex !in target.items.indices || toIndex !in target.items.indices) return false
        if (fromIndex == toIndex) return true
        val mutable = target.items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val perPage = target.itemsPerPage.coerceAtLeast(1)
        val reindexed = mutable.mapIndexed { idx, it ->
            it.copy(pageIndex = idx / perPage, slotIndex = idx % perPage)
        }
        upsertFolder(target.copy(items = reindexed))
        return true
    }

    fun moveItemToPage(folderId: String, componentKey: String, targetPageIndex: Int): Boolean {
        val target = _folders.value.find { it.folderId == folderId } ?: return false
        if (target.locked) return false
        val perPage = target.itemsPerPage.coerceAtLeast(1)
        val page = targetPageIndex.coerceAtLeast(0)
        val item = target.items.find { it.componentKey == componentKey } ?: return false
        val withoutItem = target.items.filterNot { it.componentKey == componentKey }
        val insertAt = (page * perPage).coerceAtMost(withoutItem.size)
        val mutable = withoutItem.toMutableList()
        mutable.add(insertAt, item)
        val reindexed = mutable.mapIndexed { idx, it ->
            it.copy(pageIndex = idx / perPage, slotIndex = idx % perPage)
        }
        upsertFolder(target.copy(items = reindexed))
        return true
    }

    fun moveItemBetweenFolders(
        sourceFolderId: String,
        targetFolderId: String,
        componentKey: String
    ): Boolean {
        if (sourceFolderId == targetFolderId) return true
        val source = _folders.value.find { it.folderId == sourceFolderId } ?: return false
        val target = _folders.value.find { it.folderId == targetFolderId } ?: return false
        if (source.locked || target.locked) return false
        val item = source.items.find { it.componentKey == componentKey } ?: return false

        val srcPerPage = source.itemsPerPage.coerceAtLeast(1)
        val nextSrcItems = source.items
            .filterNot { it.componentKey == componentKey }
            .mapIndexed { idx, it -> it.copy(pageIndex = idx / srcPerPage, slotIndex = idx % srcPerPage) }

        val tgtPerPage = target.itemsPerPage.coerceAtLeast(1)
        val nextTgtItems = (target.items.filterNot { it.componentKey == componentKey } + item)
            .mapIndexed { idx, it -> it.copy(pageIndex = idx / tgtPerPage, slotIndex = idx % tgtPerPage) }

        _folders.value = _folders.value.map { folder ->
            when (folder.folderId) {
                sourceFolderId -> folder.copy(items = nextSrcItems)
                targetFolderId -> folder.copy(items = nextTgtItems)
                else -> folder
            }
        }
        store?.saveFolders(_folders.value)
        return true
    }

    fun pruneInstalledComponents(installedComponentKeys: Set<String>): Int {
        var pruned = 0
        val next = _folders.value.map { folder ->
            val kept = folder.items.filter { it.componentKey in installedComponentKeys }
            pruned += (folder.items.size - kept.size)
            val perPage = folder.itemsPerPage.coerceAtLeast(1)
            folder.copy(items = kept.mapIndexed { idx, it -> it.copy(pageIndex = idx / perPage, slotIndex = idx % perPage) })
        }
        if (pruned > 0) {
            _folders.value = next
            store?.saveFolders(_folders.value)
        }
        return pruned
    }

    fun deleteFolder(folderId: String): Boolean {
        val before = _folders.value.size
        _folders.value = _folders.value.filterNot { it.folderId == folderId }
        val removed = _folders.value.size < before
        if (removed) store?.saveFolders(_folders.value)
        return removed
    }
}
