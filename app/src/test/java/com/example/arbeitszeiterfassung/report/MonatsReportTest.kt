package com.example.arbeitszeiterfassung.report

import com.example.arbeitszeiterfassung.domain.Anzeigeoptionen
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.Arbeitgeber
import com.example.arbeitszeiterfassung.domain.TagesTyp
import com.example.arbeitszeiterfassung.domain.Tageseintrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

class MonatsReportTest {

    private val daten = AppDaten(
        arbeitgeber = Arbeitgeber(
            name = "Beispiel GmbH",
            wochenarbeitszeit = 20.0,
            beginnDerAufzeichnung = LocalDate.of(2026, 10, 1),
            startSaldo = 51.90,
        ),
        anzeige = Anzeigeoptionen(vollerName = "Erika Mustermann"),
        eintraege = listOf(
            Tageseintrag(LocalDate.of(2026, 10, 3), TagesTyp.FEIERTAG),
            Tageseintrag(LocalDate.of(2026, 10, 23), TagesTyp.ARBEIT, LocalTime.of(8, 30), LocalTime.of(13, 0), notiz = "Theke; Kasse"),
        ).associateBy { it.datum },
    )

    @Test
    fun `Report enthaelt alle Tage und die Summen`() {
        val r = MonatsReportBauer.erstellen(daten, YearMonth.of(2026, 10), LocalDate.of(2026, 11, 2), Locale.GERMANY)

        assertEquals("Arbeitszeitnachweis Oktober 2026 – Erika Mustermann", r.titel)
        assertEquals(31, r.zeilen.size)
        val freitag = r.zeilen[22]
        assertEquals("23.10.", freitag.datum)
        assertEquals("Fr", freitag.wochentag)
        assertEquals("08:30", freitag.beginn)
        assertEquals("4,50", freitag.stunden)
        assertEquals("0,50", freitag.tagessaldo)
        assertEquals("Feiertag", r.zeilen[2].art)
        assertTrue(r.zeilen[2].wochenende) // 03.10.2026 ist ein Samstag

        val summen = r.summen.toMap()
        assertEquals("84,57 h", summen["Soll-Stunden"])
        assertEquals("4,50 h", summen["Ist-Stunden"])
        assertEquals("1", summen["Feiertag (Tage)"])
    }

    @Test
    fun `CSV maskiert Semikolons`() {
        val r = MonatsReportBauer.erstellen(daten, YearMonth.of(2026, 10), LocalDate.of(2026, 11, 2), Locale.GERMANY)
        val csv = MonatsReportBauer.csv(r)
        assertTrue(csv.contains("\"Theke; Kasse\""))
        assertTrue(csv.contains("Datum;Tag;Art;Beginn;Ende;Pause;Stunden;Saldo;Notiz"))
    }
}
