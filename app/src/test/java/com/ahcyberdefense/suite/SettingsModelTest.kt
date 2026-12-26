package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.domain.model.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsModelTest {

    @Test
    fun intervalValidation_enforcesBounds() {
        assertFalse(AppSettings.isValidInterval(0))
        assertFalse(AppSettings.isValidInterval(1))
        assertTrue(AppSettings.isValidInterval(2))
        assertTrue(AppSettings.isValidInterval(15))
        assertTrue(AppSettings.isValidInterval(3600))
        assertFalse(AppSettings.isValidInterval(3601))
    }
}
