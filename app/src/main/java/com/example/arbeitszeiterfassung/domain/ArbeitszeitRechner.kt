package com.example.arbeitszeiterfassung.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * Lokaler Ersatz für die Server-Berechnung der alten App.
 *
 * Rekonstruiert aus dem Dialog "Berechnung" und geprüft gegen echte Werte (Oktober 2026):
 *   20 h/Woche, 31 Kalendertage, 0 Abwesenheitstage, 1 bezahlter Feiertag
 *   Soll  = (31 / 7) * 20 - (20 / 5) * 1  = 84,57 h
 *   Saldo = 113,75 - 84,57 + 51,90        = 81,08 h
 *   Tagessaldo 4,50 h - 20 / 5            = 0,50
 */
data class Monatsergebnis(
    val monat: YearMonth,
    val kalendertage: Int,
    val abwesenheitstage: Int,
    val bezahlteAbwesenheitstage: Int,
    val sollStunden: Double,
    val istStunden: Double,
    val saldoVormonat: Double,
    val bezahlteUeberstunden: Double,
    /** Monat liegt komplett vor dem Beginn der Aufzeichnung. */
    val vorBeginn: Boolean = false,
) {
    val arbeitstage: Int get() = kalendertage - abwesenheitstage

    /** Saldo = Ist - Soll + Saldo Vormonat - ausbezahlte Überstunden */
    val saldo: Double get() = istStunden - sollStunden + saldoVormonat - bezahlteUeberstunden
}

class ArbeitszeitRechner(private val arbeitgeber: Arbeitgeber) {

    private val beginn: LocalDate get() = arbeitgeber.beginnDerAufzeichnung

    fun istVorBeginn(datum: LocalDate): Boolean = datum.isBefore(beginn)

    /** Berechnet einen einzelnen Monat mit gegebenem Saldo des Vormonats. */
    fun berechneMonat(
        monat: YearMonth,
        eintraege: Collection<Tageseintrag>,
        saldoVormonat: Double,
        bezahlteUeberstunden: Double = 0.0,
    ): Monatsergebnis {
        val ersterTag = maxOf(monat.atDay(1), beginn)
        val letzterTag = monat.atEndOfMonth()
        if (ersterTag.isAfter(letzterTag)) {
            return Monatsergebnis(monat, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, vorBeginn = true)
        }
        val imZeitraum = eintraege.filter { !it.datum.isBefore(ersterTag) && !it.datum.isAfter(letzterTag) }
        val kalendertage = (letzterTag.toEpochDay() - ersterTag.toEpochDay() + 1).toInt()

        // Jedes Datum zählt höchstens einmal
        fun tageMit(wirkung: Wirkung) =
            imZeitraum.filter { it.typ.wirkung == wirkung }.map { it.datum }.distinct().size

        val abwesenheitstage = tageMit(Wirkung.REDUZIERT_ARBEITSTAGE)
        val bezahlteTage = tageMit(Wirkung.BEZAHLTE_ABWESENHEIT)
        val arbeitstage = kalendertage - abwesenheitstage

        val soll = (arbeitstage / 7.0) * arbeitgeber.wochenarbeitszeit - arbeitgeber.tagessoll * bezahlteTage
        val ist = imZeitraum.sumOf { it.arbeitsMinuten } / 60.0

        return Monatsergebnis(
            monat = monat,
            kalendertage = kalendertage,
            abwesenheitstage = abwesenheitstage,
            bezahlteAbwesenheitstage = bezahlteTage,
            sollStunden = soll,
            istStunden = ist,
            saldoVormonat = saldoVormonat,
            bezahlteUeberstunden = bezahlteUeberstunden,
        )
    }

    /**
     * Berechnet [monat] inklusive aller Vormonate ab Beginn der Aufzeichnung,
     * damit "S. Vormonat" stimmt.
     */
    fun berechne(
        monat: YearMonth,
        eintraege: Map<LocalDate, Tageseintrag>,
        bezahlteUeberstunden: Map<YearMonth, Double> = emptyMap(),
    ): Monatsergebnis = berechneVerlauf(monat, eintraege, bezahlteUeberstunden).last()

    /** Alle Monate vom Beginn der Aufzeichnung bis einschließlich [bis]. */
    fun berechneVerlauf(
        bis: YearMonth,
        eintraege: Map<LocalDate, Tageseintrag>,
        bezahlteUeberstunden: Map<YearMonth, Double> = emptyMap(),
    ): List<Monatsergebnis> {
        val startMonat = YearMonth.from(beginn)
        if (bis.isBefore(startMonat)) {
            return listOf(Monatsergebnis(bis, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, vorBeginn = true))
        }
        val proMonat = eintraege.values.groupBy { YearMonth.from(it.datum) }
        val ergebnisse = mutableListOf<Monatsergebnis>()
        var vormonat = arbeitgeber.startSaldo
        var monat = startMonat
        while (!monat.isAfter(bis)) {
            val ergebnis = berechneMonat(
                monat,
                proMonat[monat].orEmpty(),
                vormonat,
                bezahlteUeberstunden[monat] ?: 0.0,
            )
            ergebnisse += ergebnis
            vormonat = ergebnis.saldo
            monat = monat.plusMonths(1)
        }
        return ergebnisse
    }

    /** Grüne/rote Zahl unter den Tagesstunden. Nur für Arbeitstage. */
    fun tagessaldo(tag: Tageseintrag): Double? =
        if (tag.typ != TagesTyp.ARBEIT) null else tag.arbeitsStunden - arbeitgeber.tagessoll
}
