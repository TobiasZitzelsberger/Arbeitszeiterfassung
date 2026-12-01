package com.example.arbeitszeiterfassung.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class ArbeitszeitRechnerTest {

    private val delta = 0.005

    private fun arbeit(tag: LocalDate, von: String, bis: String, pause: Int = 0) =
        Tageseintrag(tag, TagesTyp.ARBEIT, LocalTime.parse(von), LocalTime.parse(bis), pause)

    @Test
    fun `April, 42h, 5 krank, 2 Feiertage - alle Abwesenheiten ziehen das Tagessoll ab`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(wochenarbeitszeit = 42.0, beginnDerAufzeichnung = LocalDate.of(2026, 4, 1)))
        val eintraege = (6..10).map { Tageseintrag(LocalDate.of(2026, 4, it), TagesTyp.KRANK) } +
            listOf(3, 13).map { Tageseintrag(LocalDate.of(2026, 4, it), TagesTyp.FEIERTAG) }

        val m = rechner.berechneMonat(YearMonth.of(2026, 4), eintraege, saldoVormonat = 0.0)

        assertEquals(30, m.kalendertage)
        assertEquals(7, m.bezahlteAbwesenheitstage)
        // (30 / 7) * 42 - (42 / 5) * 7 = 180 - 58,8 (alte App: 133,20, da Krank pro Kalendertag)
        assertEquals(121.20, m.sollStunden, delta)
    }

    @Test
    fun `Oktober 2026 aus dem Screenshot - 20h Woche, 1 Feiertag`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(wochenarbeitszeit = 20.0, beginnDerAufzeichnung = LocalDate.of(2026, 6, 1)))
        val freitag = arbeit(LocalDate.of(2026, 10, 23), "08:30", "13:00")
        val samstag = arbeit(LocalDate.of(2026, 10, 24), "07:00", "14:30", pause = 30)
        val eintraege = listOf(
            Tageseintrag(LocalDate.of(2026, 10, 3), TagesTyp.FEIERTAG),
            freitag,
            samstag,
        )

        val m = rechner.berechneMonat(YearMonth.of(2026, 10), eintraege, saldoVormonat = 51.90)

        assertEquals(84.57, m.sollStunden, delta)
        assertEquals(11.50, m.istStunden, delta)
        // Saldo-Formel mit den echten Ist-Stunden des Monats aus dem Screenshot
        assertEquals(81.08, 113.75 - m.sollStunden + 51.90, delta)
        assertEquals(4.50, freitag.arbeitsStunden, delta)
        assertEquals(7.00, samstag.arbeitsStunden, delta)
        assertEquals(0.50, rechner.tagessaldo(freitag)!!, delta)
        assertEquals(3.00, rechner.tagessaldo(samstag)!!, delta)
    }

    @Test
    fun `Saldo wird ueber die Monate weitergereicht`() {
        val rechner = ArbeitszeitRechner(
            Arbeitgeber(wochenarbeitszeit = 7.0, beginnDerAufzeichnung = LocalDate.of(2026, 1, 1), startSaldo = 10.0)
        )
        // 7 h/Woche -> 1 h Soll pro Kalendertag. Januar 31 h Soll, 40 h Ist -> +9
        val januar = (1..20).map { arbeit(LocalDate.of(2026, 1, it), "08:00", "10:00") }
        val bezahlt = mapOf(YearMonth.of(2026, 1) to 4.0)

        val verlauf = rechner.berechneVerlauf(YearMonth.of(2026, 2), januar.associateBy { it.datum }, bezahlt)

        assertEquals(2, verlauf.size)
        assertEquals(10.0 + 40.0 - 31.0 - 4.0, verlauf[0].saldo, delta)
        assertEquals(verlauf[0].saldo, verlauf[1].saldoVormonat, delta)
        assertEquals(verlauf[0].saldo - 28.0, verlauf[1].saldo, delta)
    }

    @Test
    fun `Startmonat zaehlt erst ab Beginn der Aufzeichnung`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(wochenarbeitszeit = 35.0, beginnDerAufzeichnung = LocalDate.of(2026, 6, 16)))
        val vorher = arbeit(LocalDate.of(2026, 6, 10), "08:00", "16:00")

        val m = rechner.berechne(YearMonth.of(2026, 6), mapOf(vorher.datum to vorher))

        assertEquals(15, m.kalendertage)
        assertEquals(75.0, m.sollStunden, delta)
        assertEquals(0.0, m.istStunden, delta) // Eintrag vor Beginn zählt nicht
    }

    @Test
    fun `Monat vor Beginn der Aufzeichnung ist leer`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(beginnDerAufzeichnung = LocalDate.of(2026, 6, 1), startSaldo = 5.0))
        val m = rechner.berechne(YearMonth.of(2026, 5), emptyMap())
        assertTrue(m.vorBeginn)
        assertEquals(0.0, m.saldo, delta)
    }

    @Test
    fun `Schicht ueber Mitternacht`() {
        val t = arbeit(LocalDate.of(2026, 10, 1), "22:00", "06:00", pause = 30)
        assertTrue(t.ueberMitternacht)
        assertEquals(450, t.arbeitsMinuten)
    }

    @Test
    fun `Abwesenheiten haben keine Arbeitszeit und keinen Tagessaldo`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(beginnDerAufzeichnung = LocalDate.of(2026, 1, 1)))
        val urlaub = Tageseintrag(LocalDate.of(2026, 3, 2), TagesTyp.URLAUB, LocalTime.of(8, 0), LocalTime.of(12, 0))
        assertEquals(0, urlaub.arbeitsMinuten)
        assertNull(rechner.tagessaldo(urlaub))
    }

    @Test
    fun `Urlaub zieht das Tagessoll ab - eine Woche Urlaub entspricht der Wochenarbeitszeit`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(wochenarbeitszeit = 20.0, beginnDerAufzeichnung = LocalDate.of(2026, 11, 1)))
        // Urlaub Montag bis Freitag, 9.–13.11.2026
        val urlaub = (9..13).map { Tageseintrag(LocalDate.of(2026, 11, it), TagesTyp.URLAUB) }

        val m = rechner.berechneMonat(YearMonth.of(2026, 11), urlaub, saldoVormonat = 0.0)

        assertEquals(30, m.kalendertage) // Kalendertage werden nicht gekürzt
        assertEquals(5, m.bezahlteAbwesenheitstage)
        assertEquals(30 / 7.0 * 20.0 - 20.0, m.sollStunden, delta)
    }

    @Test
    fun `Krank zieht das Tagessoll ab - eine Woche krank entspricht der Wochenarbeitszeit`() {
        val rechner = ArbeitszeitRechner(Arbeitgeber(wochenarbeitszeit = 20.0, beginnDerAufzeichnung = LocalDate.of(2026, 11, 1)))
        // Krank Montag bis Freitag, 16.–20.11.2026
        val krank = (16..20).map { Tageseintrag(LocalDate.of(2026, 11, it), TagesTyp.KRANK) }

        val m = rechner.berechneMonat(YearMonth.of(2026, 11), krank, saldoVormonat = 0.0)

        assertEquals(5, m.bezahlteAbwesenheitstage)
        assertEquals(30 / 7.0 * 20.0 - 20.0, m.sollStunden, delta)
    }

    @Test
    fun `Sonderurlaub zaehlt wie Feiertag`() {
        val arbeitgeber = Arbeitgeber(wochenarbeitszeit = 40.0, beginnDerAufzeichnung = LocalDate.of(2026, 1, 1))
        val rechner = ArbeitszeitRechner(arbeitgeber)
        val m = rechner.berechneMonat(
            YearMonth.of(2026, 2),
            listOf(Tageseintrag(LocalDate.of(2026, 2, 5), TagesTyp.SONDERURLAUB)),
            0.0,
        )
        assertEquals(28 / 7.0 * 40.0 - 8.0, m.sollStunden, delta)
    }
}
