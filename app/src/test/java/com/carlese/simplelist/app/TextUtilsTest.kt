package com.carlese.simplelist.app

import com.carlese.simplelist.app.util.TextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextUtilsTest {
    @Test
    fun capitalizeNameTrimsCollapsesAndUppercasesFirstLetter() {
        assertEquals("Latte parzialmente scremato", TextUtils.capitalizeName("  latte   parzialmente scremato "))
        assertEquals("Pane", TextUtils.capitalizeName("Pane"))
        assertEquals("", TextUtils.capitalizeName("   "))
    }

    @Test
    fun capitalizeNameRespectsMaxLength() {
        val long = "a".repeat(120)
        assertEquals(80, TextUtils.capitalizeName(long).length)
    }

    @Test
    fun emailValidationAndNormalization() {
        assertTrue(TextUtils.isValidEmail("Mario.Rossi@Example.com"))
        assertTrue(TextUtils.isValidEmail(" test+tag@example.co.uk "))
        assertFalse(TextUtils.isValidEmail("not-an-email"))
        assertFalse(TextUtils.isValidEmail("a@b"))
        assertFalse(TextUtils.isValidEmail(""))
        assertEquals("mario@example.com", TextUtils.normalizeEmail("  Mario@Example.COM "))
    }
}
