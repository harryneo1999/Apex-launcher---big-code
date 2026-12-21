package com.apex.primehome.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIndexerTest {

    @Test
    fun `ranks exact and prefix matches above substring matches`() {
        val indexer = SearchIndexer(includeMicroResults = true)
        indexer.replaceAll(
            listOf(
                SearchIndexEntry("1", "Camera", launchCount = 1),
                SearchIndexEntry("2", "CamScanner", launchCount = 20),
                SearchIndexEntry("3", "Settings", keywords = listOf("cam"))
            )
        )
        val results = indexer.search("cam", nowMs = 1_000_000L)
        assertEquals("1", results.first().entry.id)
        assertTrue(results.size >= 2)
    }

    @Test
    fun `surfaces inline calculator micro-result first`() {
        val indexer = SearchIndexer(includeMicroResults = true)
        indexer.replaceAll(listOf(SearchIndexEntry("1", "Calculator")))
        val results = indexer.search("12 * 12", nowMs = 1_000_000L)
        assertEquals(SearchProviderType.MICRO_MATH, results.first().entry.providerType)
        assertEquals("144", results.first().inlineAnswer)
    }

    @Test
    fun `supports fuzzy subsequence fallback`() {
        val indexer = SearchIndexer(includeMicroResults = false, enableFuzzyFallback = true)
        indexer.replaceAll(listOf(SearchIndexEntry("1", "Authenticator")))
        val results = indexer.search("ath", nowMs = 1_000_000L)
        assertEquals("1", results.first().entry.id)
    }
}
