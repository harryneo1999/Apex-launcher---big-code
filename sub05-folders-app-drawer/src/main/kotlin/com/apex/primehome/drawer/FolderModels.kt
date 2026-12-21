package com.apex.primehome.drawer

enum class FolderCoverStyle {
    GRID_2X2,
    GRID_3X3,
    STACK,
    RING
}

enum class FolderLockAuthResult {
    UNLOCKED,
    CANCELLED,
    UNAVAILABLE,
    FAILED
}

data class FolderItem(
    val id: String,
    val label: String,
    val componentKey: String,
    val pageIndex: Int = 0,
    val slotIndex: Int = 0,
    val pinned: Boolean = false
)

data class FolderRecord(
    val folderId: String,
    val title: String,
    val coverStyle: FolderCoverStyle = FolderCoverStyle.GRID_2X2,
    val itemsPerPage: Int = 12,
    val locked: Boolean = false,
    val items: List<FolderItem> = emptyList()
) {
    val pageCount: Int
        get() = ((items.size + itemsPerPage - 1) / itemsPerPage.coerceAtLeast(1)).coerceAtLeast(1)
}
