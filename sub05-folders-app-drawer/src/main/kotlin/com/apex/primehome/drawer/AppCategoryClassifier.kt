package com.apex.primehome.drawer

import java.util.Locale

/**
 * Deterministic offline classifier mapping package/label signals to [AppCategory]
 * and suggesting default folder names.
 */
object AppCategoryClassifier {

    fun classify(packageName: String, label: String): AppCategory {
        val hay = "${packageName.lowercase(Locale.US)} ${label.lowercase(Locale.US)}"
        return when {
            containsAny(hay, "messages", "sms", "dialer", "phone", "whatsapp", "telegram", "discord", "slack", "mail", "gmail", "chat") ->
                AppCategory.COMMUNICATION
            containsAny(hay, "music", "spotify", "youtube", "video", "gallery", "photos", "camera", "podcast", "netflix") ->
                AppCategory.MEDIA
            containsAny(hay, "docs", "sheets", "slides", "notes", "keep", "notion", "calendar", "task", "pdf", "drive", "office") ->
                AppCategory.PRODUCTIVITY
            containsAny(hay, "bank", "pay", "wallet", "upi", "tax", "invest", "stock", "crypto", "budget") ->
                AppCategory.FINANCE
            containsAny(hay, "maps", "nav", "uber", "lyft", "transit", "metro", "weather", "compass") ->
                AppCategory.NAVIGATION
            containsAny(hay, "game", "arcade", "chess", "puzzle", "quest") ->
                AppCategory.GAMES
            containsAny(hay, "settings", "security", "files", "clock", "calculator", "installer") ->
                AppCategory.SYSTEM
            else -> AppCategory.OTHER
        }
    }

    fun suggestFolderTitle(entries: List<DrawerAppEntry>): String {
        if (entries.isEmpty()) return "Folder"
        val topCategory = entries
            .groupingBy { it.category }
            .eachCount()
            .filterKeys { it != AppCategory.OTHER }
            .maxByOrNull { it.value }
            ?.key ?: return "Folder"
        return when (topCategory) {
            AppCategory.COMMUNICATION -> "Social"
            AppCategory.MEDIA -> "Media"
            AppCategory.PRODUCTIVITY -> "Productivity"
            AppCategory.FINANCE -> "Finance"
            AppCategory.NAVIGATION -> "Travel"
            AppCategory.GAMES -> "Games"
            AppCategory.SYSTEM -> "Tools"
            AppCategory.OTHER -> "Folder"
        }
    }

    private fun containsAny(hay: String, vararg needles: String): Boolean =
        needles.any { hay.contains(it) }
}
