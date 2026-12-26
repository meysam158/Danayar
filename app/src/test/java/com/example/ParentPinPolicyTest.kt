package com.example

import com.example.core.ParentPinPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentPinPolicyTest {

    @Test
    fun `only four ASCII digits are accepted for a new PIN`() {
        assertTrue(ParentPinPolicy.isValid("4826"))
        assertFalse(ParentPinPolicy.isValid(""))
        assertFalse(ParentPinPolicy.isValid("123"))
        assertFalse(ParentPinPolicy.isValid("12345"))
        assertFalse(ParentPinPolicy.isValid("12a4"))
        assertFalse(ParentPinPolicy.isValid("۱۲۳۴"))
    }

    @Test
    fun `saved PIN must be configured and exactly match`() {
        assertTrue(ParentPinPolicy.matches("4826", "4826"))
        assertFalse(ParentPinPolicy.matches("", ""))
        assertFalse(ParentPinPolicy.matches("", "1234"))
        assertFalse(ParentPinPolicy.matches("4826", "4825"))
        assertFalse(ParentPinPolicy.matches("123", "123"))
    }
}
