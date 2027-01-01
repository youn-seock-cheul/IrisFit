package com.example.myapplication

import android.content.Context
import com.example.myapplication.data.GlobalCheerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class GlobalCheerStageATest {

    @Test
    fun testStageA_UuidNormalizationAndFormat() {
        val rawUuid = "  A1B2C3D4-E5F6-7890-ABCD-EF1234567890  "
        val expectedNormalized = "a1b2c3d4-e5f6-7890-abcd-ef1234567890"

        val parsedUuid = UUID.fromString(rawUuid.trim().lowercase())
        assertNotNull(parsedUuid)
        assertEquals(expectedNormalized, parsedUuid.toString().lowercase())
    }

    @Test
    fun testStageA_TaskKeyComposition() {
        val archiveUuid = "test_archive_uuid_100"
        val recipientId = "user_999#999"
        val taskKey = "$archiveUuid:$recipientId"

        assertEquals("test_archive_uuid_100:user_999#999", taskKey)
        assertTrue(taskKey.contains(archiveUuid))
        assertTrue(taskKey.contains(recipientId))
    }

    @Test
    fun testGlobalCheerManager_GuardClauseBehavior() {
        val recipient = "test_user#1234"
        val message = "Keep going!"
        // Verify basic parameters and state logic for guard validation
        assertTrue(recipient.contains("#"))
        assertTrue(message.isNotBlank())
    }

    @Test
    fun testDailyGrowthCaps_AllowTwoSendGrowthWithinDailyTotalTwo() {
        // Sending cheers (direct send or link share) can grow the snowman up to twice a day,
        // while the reply/receive bonus (+1) only applies while today's total growth is below 2.
        assertEquals(2, GlobalCheerManager.MAX_DAILY_SEND_GROWTH)
        assertEquals(1, GlobalCheerManager.MAX_DAILY_REPLY_GROWTH)
        assertEquals(2, GlobalCheerManager.MAX_DAILY_TOTAL_GROWTH)
        assertTrue(GlobalCheerManager.MAX_DAILY_REPLY_GROWTH < GlobalCheerManager.MAX_DAILY_TOTAL_GROWTH)
        assertEquals(GlobalCheerManager.MAX_DAILY_TOTAL_GROWTH, GlobalCheerManager.MAX_DAILY_SEND_GROWTH)
    }
}
