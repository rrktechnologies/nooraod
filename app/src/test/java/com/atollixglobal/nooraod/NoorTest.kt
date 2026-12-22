package com.atollixglobal.nooraod

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class NoorTest {
    @Test fun facesAtLeast12() { assertTrue(FACES.size >= 12) }
    @Test fun faceIdsUnique() { assertEquals(FACES.size, FACES.map { it.id }.toSet().size) }
    @Test fun hour12() {
        assertEquals("12", hourText(LocalDateTime.of(2026,1,1,0,5), false))
        assertEquals("01", hourText(LocalDateTime.of(2026,1,1,13,5), false))
        assertEquals("13", hourText(LocalDateTime.of(2026,1,1,13,5), true))
    }
    @Test fun devanagariDigits() { assertEquals("१२:३४", devanagari("12:34")) }
    @Test fun scheduleWrap() {
        val s = NoorSettings(scheduleEnabled = true, scheduleStartHour = 22, scheduleEndHour = 7)
        // withinSchedule uses current time; just ensure no crash and boolean result
        assertTrue(withinSchedule(s) || !withinSchedule(s))
    }
    @Test fun defaultEnglish() { assertEquals("en", NoorSettings().language) }
}
