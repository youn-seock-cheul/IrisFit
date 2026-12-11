package com.example.myapplication

import com.example.myapplication.data.repository.RepositoryLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

class RepositoryLockTest {

    @Test
    fun testRepositoryLock_ExecutionAndReentrancy() {
        var count = 0
        val result = RepositoryLock.withLock {
            count += 1
            // Reentrancy check on same thread
            RepositoryLock.withLock {
                count += 1
            }
            count
        }

        assertEquals(2, result)
        assertEquals(2, count)
        assertFalse(RepositoryLock.isLocked())
    }

    @Test
    fun testRepositoryLock_ExceptionSafety() {
        var lockReleased = false
        try {
            RepositoryLock.withLock {
                throw RuntimeException("Simulated exception inside lock")
            }
        } catch (e: Exception) {
            assertEquals("Simulated exception inside lock", e.message)
            lockReleased = !RepositoryLock.isLocked()
        }

        assertTrue(lockReleased)
        assertFalse(RepositoryLock.isLocked())
    }

    @Test
    fun testRepositoryLock_Concurrency() {
        val threadCount = 10
        val executor = Executors.newFixedThreadPool(threadCount)
        val latch = CountDownLatch(threadCount)
        var sharedCounter = 0

        for (i in 0 until threadCount) {
            executor.execute {
                try {
                    RepositoryLock.withLock {
                        val current = sharedCounter
                        Thread.sleep(10)
                        sharedCounter = current + 1
                    }
                } finally {
                    latch.countDown()
                }
            }
        }

        latch.await()
        executor.shutdown()

        assertEquals(threadCount, sharedCounter)
        assertFalse(RepositoryLock.isLocked())
    }
}
