package com.example.myapplication

import com.example.myapplication.data.repository.EyeBatteryRepository
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EyeBatteryRepositoryTest {

    @Test
    fun testEyeBatteryRepository_StateFlowInitial() {
        val flow = EyeBatteryRepository.currentSnapshotFlow
        assertNotNull(flow)
        assertNull(flow.value)
    }
}
