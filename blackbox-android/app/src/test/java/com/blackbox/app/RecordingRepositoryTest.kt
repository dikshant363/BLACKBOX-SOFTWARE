package com.blackbox.app

import com.blackbox.app.core.database.InMemoryRecordingRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingRepositoryTest {
    @Test
    fun searchesTitlesAndTranscriptText() {
        val repo = InMemoryRecordingRepository()
        val hits = repo.search("concrete footbridge")
        assertEquals(1, hits.size)
        assertEquals("20261221_171500", hits.first().id)
    }

    @Test
    fun filtersFavoritesAndGpsTracks() {
        val repo = InMemoryRecordingRepository()
        assertEquals(1, repo.search("", favoritesOnly = true).size)
        assertEquals(1, repo.search("", gpsOnly = true).size)
    }

    @Test
    fun togglesFavoriteAndRenamesSafely() {
        val repo = InMemoryRecordingRepository()
        val id = "20261221_171500"
        assertFalse(repo.findById(id)!!.isFavorite)

        repo.toggleFavorite(id)
        assertTrue(repo.findById(id)!!.isFavorite)

        repo.rename(id, "   ")
        assertEquals("Outdoor Park Voice Memo", repo.findById(id)!!.title)

        repo.rename(id, "Collar Wind Test")
        assertEquals("Collar Wind Test", repo.findById(id)!!.title)
    }

    @Test
    fun addsHighlightAndDeletesRecording() {
        val repo = InMemoryRecordingRepository()
        val id = "20261222_093000"
        val before = repo.findById(id)!!.highlights.size

        repo.addHighlight(id, 300_000L, "Check RF gap")
        assertEquals(before + 1, repo.findById(id)!!.highlights.size)

        assertNotNull(repo.findById(id))
        repo.delete(id)
        assertNull(repo.findById(id))
    }
}
