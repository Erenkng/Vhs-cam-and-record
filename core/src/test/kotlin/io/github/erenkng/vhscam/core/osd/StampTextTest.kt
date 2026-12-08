package io.github.erenkng.vhscam.core.osd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StampTextTest {

    @Test
    fun typedTextStaysOnOneLineAndShort() {
        assertEquals("YAZ  TATİLİ", StampText.typed("YAZ\n TATİLİ"))
        assertEquals(StampText.MAX_LENGTH, StampText.typed("X".repeat(40)).length)
        // Spaces survive while typing, so the next word can follow.
        assertEquals("YAZ ", StampText.typed("YAZ "))
    }

    @Test
    fun printedTextIsTidied() {
        assertEquals("YAZ TATİLİ '98", StampText.printed("  YAZ   TATİLİ '98 "))
        assertNull(StampText.printed("   "))
        assertNull(StampText.printed(""))
    }

    @Test
    fun segmentDisplaysPrintTurkishLettersPlain() {
        assertEquals("YAZ TATILI '98", StampText.forSegments("Yaz tatili '98"))
        assertEquals("SIGIRCIK GUNES", StampText.forSegments("Şığırcık Güneş"))
        assertEquals("ISTANBUL", StampText.forSegments("İstanbul"))
        // What the LEDs can't show leaves a gap rather than a wrong letter.
        assertEquals("A B", StampText.forSegments("A#B"))
    }

    @Test
    fun everyLetterAndDigitLightsSomething() {
        for (ch in ('A'..'Z') + ('0'..'9')) {
            val segments = assertNotNull(SegmentFont.segments(ch), "$ch")
            assertTrue(segments.isNotEmpty(), "$ch lights nothing")
            assertTrue(segments.all { it in "abcdefgGhijklm" }, "$ch uses an unknown segment")
        }
    }

    @Test
    fun digitsKeepTheirSevenSegments() {
        // The date always used seven segments; the middle bar is both halves.
        assertEquals("abcdefgG", SegmentFont.segments('8'))
        assertEquals("bc", SegmentFont.segments('1'))
        assertTrue(SegmentFont.segments('0')!!.none { it in "gGhijklm" })
    }
}
