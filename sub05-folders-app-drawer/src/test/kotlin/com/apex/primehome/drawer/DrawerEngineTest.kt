package com.apex.primehome.drawer

import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerEngineTest {

    @Test
    fun `filters by work tab, custom tab, hides hidden apps, and ranks prefix matches`() {
        val engine = DrawerEngine()
        engine.setTabs(
            listOf(
                DrawerTabSpec("all", "All", orderIndex = 0),
                DrawerTabSpec("work", "Work", workOnly = true, orderIndex = 1),
                DrawerTabSpec("games", "Games", customTabId = "grp_games", orderIndex = 2)
            )
        )
        engine.setEntries(
            listOf(
                DrawerAppEntry("com.work.mail", "Main", "Work Mail", isWorkProfile = true),
                DrawerAppEntry("com.hidden", "Main", "Secret", hidden = true),
                DrawerAppEntry("com.calc", "Main", "Calculator"),
                DrawerAppEntry("com.cal", "Main", "Calendar"),
                DrawerAppEntry("com.chess", "Main", "Chess", customTabId = "grp_games")
            )
        )
        assertEquals(1, engine.query(tabId = "work").size)
        assertEquals("Chess", engine.query(tabId = "games").first().label)

        val search = engine.query(searchQuery = "cal")
        assertEquals(2, search.size)
        assertEquals("Calendar", search.first().label)
    }
}
