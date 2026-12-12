package com.example.myapplication

import com.example.myapplication.data.repository.UserPreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class UserPreferencesRepositoryTest {

    @Test
    fun testUserPreferencesRepository_StateFlowInitial() {
        val flow = UserPreferencesRepository.selectedLanguage
        assertNotNull(flow)
        assertEquals("ko", flow.value)
    }
}
