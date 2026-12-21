package com.apex.primehome.drawer

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists folder records and nested items across process restarts,
 * with versioned backup/restore export & import.
 */
class FolderStore(
    context: Context,
    prefsName: String = "apex_folders_store"
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun saveFolders(folders: List<FolderRecord>) {
        prefs.edit()
            .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
            .putString(KEY_FOLDERS, encode(folders))
            .apply()
    }

    fun loadFolders(): List<FolderRecord> {
        val raw = prefs.getString(KEY_FOLDERS, "").orEmpty()
        return decode(raw)
    }

    fun exportBackupMap(): Map<String, String> = mapOf(
        KEY_SCHEMA_VERSION to SCHEMA_VERSION.toString(),
        KEY_FOLDERS to encode(loadFolders())
    )

    fun importBackupMap(map: Map<String, String>): List<FolderRecord> {
        val raw = map[KEY_FOLDERS].orEmpty()
        val restored = decode(raw)
        saveFolders(restored)
        return restored
    }

    private fun encode(folders: List<FolderRecord>): String =
        folders.joinToString("\n") { folder ->
            val itemsBlob = folder.items.joinToString(";") { item ->
                listOf(
                    escape(item.id),
                    escape(item.label),
                    escape(item.componentKey),
                    item.pageIndex.toString(),
                    item.slotIndex.toString(),
                    item.pinned.toString()
                ).joinToString(",")
            }
            listOf(
                escape(folder.folderId),
                escape(folder.title),
                folder.coverStyle.name,
                folder.itemsPerPage.toString(),
                folder.locked.toString(),
                itemsBlob
            ).joinToString("|")
        }

    private fun decode(raw: String): List<FolderRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 6) return@mapNotNull null
            val cover = runCatching { FolderCoverStyle.valueOf(parts[2]) }
                .getOrDefault(FolderCoverStyle.GRID_2X2)
            val items = if (parts[5].isBlank()) emptyList() else {
                parts[5].split(';').mapNotNull { blob ->
                    val f = blob.split(',')
                    if (f.size < 6) return@mapNotNull null
                    FolderItem(
                        id = unescape(f[0]),
                        label = unescape(f[1]),
                        componentKey = unescape(f[2]),
                        pageIndex = f[3].toIntOrNull() ?: 0,
                        slotIndex = f[4].toIntOrNull() ?: 0,
                        pinned = f[5].toBooleanStrictOrNull() ?: false
                    )
                }
            }
            FolderRecord(
                folderId = unescape(parts[0]),
                title = unescape(parts[1]),
                coverStyle = cover,
                itemsPerPage = (parts[3].toIntOrNull() ?: 12).coerceIn(4, 25),
                locked = parts[4].toBooleanStrictOrNull() ?: false,
                items = items
            )
        }
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "%7C").replace(";", "%3B").replace(",", "%2C").replace("\n", "%0A")

    private fun unescape(s: String): String =
        s.replace("%0A", "\n").replace("%2C", ",").replace("%3B", ";").replace("%7C", "|").replace("\\\\", "\\")

    private companion object {
        const val SCHEMA_VERSION = 1
        const val KEY_SCHEMA_VERSION = "schema_version"
        const val KEY_FOLDERS = "folders_v1"
    }
}
