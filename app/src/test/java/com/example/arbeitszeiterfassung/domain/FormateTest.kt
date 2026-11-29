package com.example.arbeitszeiterfassung.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class FormateTest {
    private val de = Locale.GERMANY

    @Test
    fun `Dezimalformat wie in der alten App`() {
        assertEquals("84,57 h", StundenFormat.stunden(84.5714, true, de))
        assertEquals("0,50", StundenFormat.zahl(0.5, true, de))
        assertEquals("-1,25", StundenFormat.zahl(-1.25, true, de))
        assertEquals("0,00", StundenFormat.zahl(-0.001, true, de)) // kein "-0,00"
    }

    @Test
    fun `Stunden-Minuten-Format`() {
        assertEquals("170:30", StundenFormat.stunden(170.5, false, de))
        assertEquals("84:34", StundenFormat.zahl(84.5714, false, de))
        assertEquals("-0:30", StundenFormat.zahl(-0.5, false, de))
        assertEquals("0:00", StundenFormat.zahl(-0.001, false, de))
    }

    @Test
    fun `Eingaben werden verstanden`() {
        assertEquals(20.5, StundenFormat.parse("20,5")!!, 1e-9)
        assertEquals(20.5, StundenFormat.parse("20.5")!!, 1e-9)
        assertEquals(1.5, StundenFormat.parse("1:30")!!, 1e-9)
        assertEquals(-2.0, StundenFormat.parse("-2")!!, 1e-9)
        assertEquals(-0.5, StundenFormat.parse("-0:30")!!, 1e-9)
        assertEquals(8.0, StundenFormat.parse(" 8 h")!!, 1e-9)
        assertNull(StundenFormat.parse(""))
        assertNull(StundenFormat.parse("abc"))
        assertNull(StundenFormat.parse("1:75"))
    }

    @Test
    fun `Datumstexte auf Deutsch`() {
        assertEquals("Freitag, 23. Oktober 2026", Datumstexte.tagLang(LocalDate.of(2026, 10, 23)))
        assertEquals("Oktober 2026", Datumstexte.monatJahr(YearMonth.of(2026, 10)))
        assertEquals("01.06.26", Datumstexte.kurz(LocalDate.of(2026, 6, 1)))
        assertEquals("Fr", Datumstexte.wochentagKurz(DayOfWeek.FRIDAY))
    }
}
