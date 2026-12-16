package com.example.myapplication

import com.example.myapplication.session.*
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class CompletionRepositoryTest {
    private class Storage : CompletionStorage {
        var text = ""
        var fail = false
        override fun read(): String {
            if (fail) throw IllegalStateException("Simulated disk read failure")
            return text
        }
        override fun write(value: String): Boolean {
            if (fail) throw IllegalStateException("Simulated disk write failure")
            text = value
            return true
        }
    }
    private fun record(index: Int = 1) = CompletionRecord(UUID(0, index.toLong()).toString(),
        index.toLong(), "2026-11-01")

    @Test fun recordsRoundTripAndDuplicateConfirmationCountsOnce() {
        val storage = Storage()
        val repo = CompletionRepository(storage)
        val first = record()
        repo.save(first)
        repo.save(first.copy(completedLocalDate = "2026-11-02"))
        assertEquals(listOf(first), CompletionRepository(storage).records())
    }

    @Test fun failedSaveDoesNotPublishSuccessAndCanBeRetried() {
        val storage = Storage()
        val repo = CompletionRepository(storage)
        storage.fail = true
        assertTrue(repo.save(record()).isFailure)
        storage.fail = false
        assertTrue(repo.records().isEmpty())
        assertEquals(1, repo.save(record()).getOrNull()?.size)
        assertEquals(1, CompletionRepository(storage).records().size)
    }

    @Test fun retainsMoreThanHundredAndPreservesOriginalLocalDate() {
        val storage = Storage()
        val repo = CompletionRepository(storage)
        for (i in 1..101) repo.save(record(i))
        val rows = CompletionRepository(storage).records()
        assertEquals(101, rows.size)
        assertEquals(record(1), rows.first())
        assertEquals("2026-11-01", rows.last().completedLocalDate)
    }

    @Test fun corruptedRecordsAreNotSilentlyOverwrittenButCanBeExplicitlyDeleted() {
        val storage = Storage().apply { text = "unrecognized format" }
        val repo = CompletionRepository(storage)
        assertTrue(repo.save(record()).isFailure)
        assertEquals("unrecognized format", storage.text)
        repo.clear()
        assertTrue(CompletionRepository(storage).records().isEmpty())
    }

    @Test fun failedDeleteDoesNotDiscardExistingRecords() {
        val storage = Storage()
        val repo = CompletionRepository(storage)
        repo.save(record())
        storage.fail = true
        assertTrue(repo.clear().isFailure)
        storage.fail = false
        assertEquals(1, repo.records().size)
        repo.clear()
        assertTrue(CompletionRepository(storage).records().isEmpty())
    }

    @Test fun testReadFailure_ReturnsResultFailureOnSaveAndClear() {
        val storage = Storage()
        val repo = CompletionRepository(storage)
        repo.save(record(1))
        storage.fail = true
        val freshRepo = CompletionRepository(storage)
        val saveRes = freshRepo.save(record(2))
        assertTrue(saveRes.isFailure)
        assertEquals("Simulated disk read failure", saveRes.exceptionOrNull()?.cause?.message)
        val clearRes = freshRepo.clear()
        assertTrue(clearRes.isFailure)
    }

    @Test fun testMarkerClearFailure_IndependentFromCompletionRepository() {
        val storage = Storage()
        val markerPrefs = MarkerPreferences(storage)
        markerPrefs.save(MarkerPreference(2, 3))
        assertEquals(MarkerPreference(2, 3), markerPrefs.read())
        storage.fail = true
        assertThrows(IllegalStateException::class.java) { markerPrefs.clear() }
        storage.fail = false
        assertEquals(MarkerPreference(2, 3), markerPrefs.read())
    }

    @Test fun testPartialDelete_RepoSuccessAndMarkerFailure() {
        val repoStorage = Storage()
        val markerStorage = Storage()
        val repo = CompletionRepository(repoStorage)
        val markerPrefs = MarkerPreferences(markerStorage)

        repo.save(record(1))
        markerPrefs.save(MarkerPreference(3, 3))

        markerStorage.fail = true // Marker만 실패 유도

        val repoClearRes = repo.clear()
        val markerClearFailed = try { markerPrefs.clear(); false } catch (_: Exception) { true }

        assertTrue(repoClearRes.isSuccess)
        assertTrue(markerClearFailed)
        assertTrue(repo.records().isEmpty())
        markerStorage.fail = false
        assertEquals(MarkerPreference(3, 3), markerPrefs.read())
    }

    @Test fun testPartialDelete_RepoFailureAndMarkerSuccess() {
        val repoStorage = Storage()
        val markerStorage = Storage()
        val repo = CompletionRepository(repoStorage)
        val markerPrefs = MarkerPreferences(markerStorage)

        repo.save(record(1))
        markerPrefs.save(MarkerPreference(3, 3))

        repoStorage.fail = true // Repo만 실패 유도

        val repoClearRes = repo.clear()
        val markerClearSuccess = try { markerPrefs.clear(); true } catch (_: Exception) { false }

        assertTrue(repoClearRes.isFailure)
        assertTrue(markerClearSuccess)
        assertNull(markerPrefs.read())
    }
}
