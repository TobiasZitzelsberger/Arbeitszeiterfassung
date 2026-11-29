package com.example.arbeitszeiterfassung.data

import com.example.arbeitszeiterfassung.domain.Anzeigeoptionen
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.Arbeitgeber
import com.example.arbeitszeiterfassung.domain.Programmansicht
import com.example.arbeitszeiterfassung.domain.TagesTyp
import com.example.arbeitszeiterfassung.domain.Tageseintrag
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class JsonCodecTest {

    private val beispiel = AppDaten(
        arbeitgeber = Arbeitgeber(
            name = "Beispiel GmbH",
            wochenarbeitszeit = 20.0,
            tageProWoche = 5,
            beginnDerAufzeichnung = LocalDate.of(2026, 6, 1),
            startSaldo = -3.25,
        ),
        anzeige = Anzeigeoptionen(
            vollerName = "Erika Mustermann",
            programmansicht = Programmansicht.LETZTER_MONAT,
            erweiterterTagessaldo = false,
            dezimalformat = false,
            umgekehrteSortierung = true,
        ),
        eintraege = listOf(
            Tageseintrag(LocalDate.of(2026, 10, 3), TagesTyp.FEIERTAG),
            Tageseintrag(LocalDate.of(2026, 10, 23), TagesTyp.ARBEIT, LocalTime.of(8, 30), LocalTime.of(13, 0)),
            Tageseintrag(
                LocalDate.of(2026, 10, 24), TagesTyp.ARBEIT, LocalTime.of(7, 0), LocalTime.of(14, 30),
                pauseMinuten = 30, notiz = "Inventur; \"Lager\"",
            ),
        ).associateBy { it.datum },
        bezahlteUeberstunden = mapOf(YearMonth.of(2026, 9) to 10.5),
        zuletztAngezeigt = YearMonth.of(2026, 10),
        eingerichtet = true,
    )

    @Test
    fun `Speichern und Laden ergibt denselben Stand`() {
        val json = JsonCodec.toJson(beispiel)
        assertEquals(beispiel, JsonCodec.fromJson(json))
    }

    @Test
    fun `Fehlende optionale Felder bekommen Standardwerte`() {
        val json = """
            {"format":"arbeitszeiterfassung","version":1,
             "arbeitgeber":{"beginnDerAufzeichnung":"2026-06-01"},
             "eintraege":[{"datum":"2026-10-23","beginn":"08:30","ende":"13:00"}]}
        """.trimIndent()
        val daten = JsonCodec.fromJson(json)
        assertEquals(40.0, daten.arbeitgeber.wochenarbeitszeit, 0.0)
        assertEquals(Anzeigeoptionen(), daten.anzeige)
        assertEquals(TagesTyp.ARBEIT, daten.eintraege.getValue(LocalDate.of(2026, 10, 23)).typ)
    }

    @Test(expected = UngueltigeDatenException::class)
    fun `Fremde Dateien werden abgelehnt`() {
        JsonCodec.fromJson("""{"hallo":"welt"}""")
    }

    @Test(expected = UngueltigeDatenException::class)
    fun `Kaputtes JSON wird abgelehnt`() {
        JsonCodec.fromJson("{kein json")
    }
}
