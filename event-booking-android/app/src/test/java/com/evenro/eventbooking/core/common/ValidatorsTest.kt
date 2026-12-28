package com.evenro.eventbooking.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {
    @Test
    fun `email validation accepts common addresses and rejects malformed input`() {
        assertTrue(Validators.isEmailValid("linxia@example.com"))
        assertTrue(Validators.isEmailValid("  user.name+tag@sub.domain.cn  "))
        assertFalse(Validators.isEmailValid(""))
        assertFalse(Validators.isEmailValid("plainaddress"))
        assertFalse(Validators.isEmailValid("missing@domain"))
        assertFalse(Validators.isEmailValid("@example.com"))
        assertFalse(Validators.isEmailValid("a b@example.com"))
    }

    @Test
    fun `password strength requires at least 8 chars with letter and digit`() {
        assertTrue(Validators.isPasswordStrong("evenro2026"))
        assertTrue(Validators.isPasswordStrong("A1b2C3d4"))
        assertFalse(Validators.isPasswordStrong("short1a"))
        assertFalse(Validators.isPasswordStrong("onlyletters"))
        assertFalse(Validators.isPasswordStrong("12345678"))
        assertFalse(Validators.isPasswordStrong(""))
    }

    @Test
    fun `confirm password must be non-empty and equal`() {
        assertTrue(Validators.doPasswordsMatch("evenro2026", "evenro2026"))
        assertFalse(Validators.doPasswordsMatch("evenro2026", "evenro2027"))
        assertFalse(Validators.doPasswordsMatch("", ""))
    }

    @Test
    fun `display name rejects blank strings`() {
        assertTrue(Validators.isDisplayNameValid("林夏"))
        assertFalse(Validators.isDisplayNameValid("   "))
        assertFalse(Validators.isDisplayNameValid(""))
    }

    @Test
    fun `otp requires exactly six digits`() {
        assertTrue(Validators.isOtpValid("826419"))
        assertFalse(Validators.isOtpValid("82641"))
        assertFalse(Validators.isOtpValid("82641a"))
        assertFalse(Validators.isOtpValid(""))
    }

    @Test
    fun `digitsOnly strips non digits and limits length`() {
        assertEquals("826419", Validators.digitsOnly("82a64-19xyz", 6))
        assertEquals("1234", Validators.digitsOnly("12 34 56", 4))
        assertEquals("", Validators.digitsOnly("abc"))
    }
}
