package com.apex.primehome.drawer

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryClassifierTest {

    @Test
    fun `classifies common apps and suggests folder names`() {
        assertEquals(AppCategory.COMMUNICATION, AppCategoryClassifier.classify("com.whatsapp", "WhatsApp"))
        assertEquals(AppCategory.FINANCE, AppCategoryClassifier.classify("com.bank.app", "Wallet"))

        val entries = listOf(
            DrawerAppEntry("com.a", "Main", "Alpha", category = AppCategory.MEDIA),
            DrawerAppEntry("com.b", "Main", "Beta", category = AppCategory.MEDIA)
        )
        assertEquals("Media", AppCategoryClassifier.suggestFolderTitle(entries))
    }
}
