package com.example.arbeitszeiterfassung.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Stundenanzeige wie in der alten App: "170,50 h" (Dezimalformat) oder "170:30".
 * Das Dezimaltrennzeichen kommt aus den Systemeinstellungen.
 */
object StundenFormat {

    /** Mit Einheit: "84,57 h" bzw. "84:34". */
    fun stunden(wert: Double, dezimal: Boolean, locale: Locale = Locale.getDefault()): String =
        if (dezimal) zahl(wert, true, locale) + " h" else zahl(wert, false, locale)

    /** Ohne Einheit: "0,50" bzw. "0:30". */
    fun zahl(wert: Double, dezimal: Boolean, locale: Locale = Locale.getDefault()): String {
        return if (dezimal) {
            String.format(locale, "%.2f", gerundet(wert))
        } else {
            val minuten = (abs(wert) * 60).roundToLong()
            val vorzeichen = if (wert < 0 && minuten > 0) "-" else ""
            String.format(locale, "%s%d:%02d", vorzeichen, minuten / 60, minuten % 60)
        }
    }

    /** Rundet auf 2 Stellen und vermeidet "-0,00". */
    private fun gerundet(wert: Double): Double {
        val r = Math.round(wert * 100) / 100.0
        return if (r == 0.0) 0.0 else r
    }

    /** Für Eingabefelder: immer Dezimal mit System-Trennzeichen, ohne Einheit. */
    fun eingabe(wert: Double, locale: Locale = Locale.getDefault()): String =
        String.format(locale, "%.2f", gerundet(wert))

    /** Akzeptiert "1,5", "1.5", "-2" und "1:30". Liefert null bei ungültiger Eingabe. */
    fun parse(text: String): Double? {
        val t = text.trim().replace(" ", "").removeSuffix("h")
        if (t.isEmpty()) return null
        if (":" in t) {
            val negativ = t.startsWith("-")
            val teile = t.removePrefix("-").split(":")
            if (teile.size != 2) return null
            val h = teile[0].toLongOrNull() ?: return null
            val m = teile[1].toLongOrNull() ?: return null
            if (m !in 0..59 || h < 0) return null
            val wert = h + m / 60.0
            return if (negativ) -wert else wert
        }
        return t.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}

object Datumstexte {
    private val DEUTSCH: Locale = Locale.GERMANY

    private val tagLang = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", DEUTSCH)
    private val monatJahr = DateTimeFormatter.ofPattern("MMMM yyyy", DEUTSCH)
    private val kurz = DateTimeFormatter.ofPattern("dd.MM.yy", DEUTSCH)
    private val lang = DateTimeFormatter.ofPattern("dd.MM.yyyy", DEUTSCH)
    private val tagMonat = DateTimeFormatter.ofPattern("dd.MM.", DEUTSCH)
    private val uhrzeit = DateTimeFormatter.ofPattern("HH:mm", DEUTSCH)

    /** "Freitag, 23. Oktober 2026" */
    fun tagLang(datum: LocalDate): String = tagLang.format(datum)

    /** "Oktober 2026" */
    fun monatJahr(monat: YearMonth): String = monatJahr.format(monat)

    /** "01.06.26" */
    fun kurz(datum: LocalDate): String = kurz.format(datum)

    /** "01.06.2026" */
    fun lang(datum: LocalDate): String = lang.format(datum)

    /** "23.10." */
    fun tagMonat(datum: LocalDate): String = tagMonat.format(datum)

    /** "Fr" */
    fun wochentagKurz(tag: DayOfWeek): String =
        tag.getDisplayName(TextStyle.SHORT, DEUTSCH).removeSuffix(".")

    /** "08:30" */
    fun uhrzeit(zeit: LocalTime): String = uhrzeit.format(zeit)
}
