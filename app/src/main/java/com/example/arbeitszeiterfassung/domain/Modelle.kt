package com.example.arbeitszeiterfassung.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/** Wie ein Tag in die Sollstunden eingeht (siehe Dialog "Berechnung"). */
enum class Wirkung {
    /** Normaler Arbeitstag: zählt als Ist-Stunden. */
    KEINE,

    /** Wird von den Kalendertagen abgezogen ("Abwesenheitstage", z. B. Krank). */
    REDUZIERT_ARBEITSTAGE,

    /** Zieht pro Tag das Tagessoll (Wochenarbeitszeit / Arbeitstage pro Woche) von den Sollstunden ab (Feiertag, Urlaub, Sonderurlaub). */
    BEZAHLTE_ABWESENHEIT,
}

enum class TagesTyp(
    val bezeichnung: String,
    val symbol: String,
    val wirkung: Wirkung,
    val erklaerung: String,
) {
    ARBEIT("Arbeit", "💼", Wirkung.KEINE, "Arbeitszeit mit Beginn, Ende und Pause"),
    URLAUB("Urlaub", "🏖️", Wirkung.BEZAHLTE_ABWESENHEIT, "Das Tagessoll wird abgezogen. Nur an Tagen eintragen, an denen du sonst arbeiten würdest."),
    KRANK("Krank", "🤒", Wirkung.REDUZIERT_ARBEITSTAGE, "Wird von den Kalendertagen abgezogen"),
    FEIERTAG("Feiertag", "🎉", Wirkung.BEZAHLTE_ABWESENHEIT, "Bezahlte Abwesenheit: das Tagessoll wird abgezogen"),
    SONDERURLAUB("Sonderurlaub", "🕊️", Wirkung.BEZAHLTE_ABWESENHEIT, "Bezahlte Freistellung, z. B. Todesfall: das Tagessoll wird abgezogen"),
}

/** Ein Tag in der Monatsliste. Arbeitszeit gibt es nur beim Typ [TagesTyp.ARBEIT]. */
data class Tageseintrag(
    val datum: LocalDate,
    val typ: TagesTyp = TagesTyp.ARBEIT,
    val beginn: LocalTime? = null,
    val ende: LocalTime? = null,
    val pauseMinuten: Int = 0,
    val notiz: String = "",
) {
    /** Ende vor Beginn = Schicht über Mitternacht. */
    val ueberMitternacht: Boolean
        get() = beginn != null && ende != null && ende.isBefore(beginn)

    val bruttoMinuten: Long
        get() {
            if (typ != TagesTyp.ARBEIT || beginn == null || ende == null) return 0
            var minuten = Duration.between(beginn, ende).toMinutes()
            if (minuten < 0) minuten += 24 * 60
            return minuten
        }

    val arbeitsMinuten: Long
        get() = (bruttoMinuten - pauseMinuten).coerceAtLeast(0)

    val arbeitsStunden: Double
        get() = arbeitsMinuten / 60.0
}

/** Arbeitgeberbezogene Werte, die in die Berechnung eingehen. */
data class Arbeitgeber(
    val name: String = "",
    val wochenarbeitszeit: Double = 40.0,
    /** Teiler für das Tagessoll (Feiertage, Tagessaldo). Standard: 5-Tage-Woche. */
    val tageProWoche: Int = 5,
    val beginnDerAufzeichnung: LocalDate,
    /** Übertrag aus der Zeit vor Beginn der Aufzeichnung (z. B. Saldo aus der alten App). */
    val startSaldo: Double = 0.0,
) {
    val tagessoll: Double
        get() = if (tageProWoche > 0) wochenarbeitszeit / tageProWoche else 0.0
}

enum class Programmansicht(val bezeichnung: String) {
    AKTUELLER_MONAT("Aktueller Monat"),
    LETZTER_MONAT("Zuletzt angezeigter Monat"),
}

/** Einstellungen unter "Allgemeines". */
data class Anzeigeoptionen(
    val vollerName: String = "",
    val programmansicht: Programmansicht = Programmansicht.AKTUELLER_MONAT,
    val erweiterterTagessaldo: Boolean = true,
    val dezimalformat: Boolean = true,
    val umgekehrteSortierung: Boolean = false,
)

/** Alles, was die App speichert. */
data class AppDaten(
    val arbeitgeber: Arbeitgeber,
    val anzeige: Anzeigeoptionen = Anzeigeoptionen(),
    val eintraege: Map<LocalDate, Tageseintrag> = emptyMap(),
    val bezahlteUeberstunden: Map<YearMonth, Double> = emptyMap(),
    val zuletztAngezeigt: YearMonth? = null,
    /** false, bis der Arbeitgeber einmal in den Einstellungen gespeichert wurde. */
    val eingerichtet: Boolean = false,
) {
    companion object {
        fun neu(heute: LocalDate = LocalDate.now()) = AppDaten(
            arbeitgeber = Arbeitgeber(beginnDerAufzeichnung = heute.withDayOfMonth(1)),
        )
    }
}
