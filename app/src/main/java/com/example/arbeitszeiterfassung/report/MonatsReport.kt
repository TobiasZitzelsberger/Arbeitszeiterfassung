package com.example.arbeitszeiterfassung.report

import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.ArbeitszeitRechner
import com.example.arbeitszeiterfassung.domain.Datumstexte
import com.example.arbeitszeiterfassung.domain.StundenFormat
import com.example.arbeitszeiterfassung.domain.TagesTyp
import com.example.arbeitszeiterfassung.domain.Wirkung
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

data class ReportZeile(
    val datum: String,
    val wochentag: String,
    val art: String,
    val beginn: String,
    val ende: String,
    val pause: String,
    val stunden: String,
    val tagessaldo: String,
    val notiz: String,
    val wochenende: Boolean,
)

data class MonatsReport(
    val monat: YearMonth,
    val titel: String,
    val untertitel: String,
    val zeilen: List<ReportZeile>,
    val summen: List<Pair<String, String>>,
    val fusszeile: String,
)

/** Baut den Monatsreport (Grundlage für PDF und CSV). Reines Kotlin, daher testbar. */
object MonatsReportBauer {

    val SPALTEN = listOf("Datum", "Tag", "Art", "Beginn", "Ende", "Pause", "Stunden", "Saldo", "Notiz")

    fun erstellen(
        daten: AppDaten,
        monat: YearMonth,
        erstelltAm: LocalDate = LocalDate.now(),
        locale: Locale = Locale.getDefault(),
    ): MonatsReport {
        val rechner = ArbeitszeitRechner(daten.arbeitgeber)
        val ergebnis = rechner.berechne(monat, daten.eintraege, daten.bezahlteUeberstunden)
        val dez = daten.anzeige.dezimalformat
        fun h(wert: Double) = StundenFormat.stunden(wert, dez, locale)
        fun z(wert: Double) = StundenFormat.zahl(wert, dez, locale)

        val name = daten.anzeige.vollerName.trim()
        val titel = buildString {
            append("Arbeitszeitnachweis ")
            append(Datumstexte.monatJahr(monat))
            if (name.isNotEmpty()) append(" – ").append(name)
        }
        val untertitel = listOfNotNull(
            daten.arbeitgeber.name.trim().takeIf { it.isNotEmpty() }?.let { "Arbeitgeber: $it" },
            "Wochenarbeitszeit: ${h(daten.arbeitgeber.wochenarbeitszeit)}",
            "Beginn der Aufzeichnung: ${Datumstexte.lang(daten.arbeitgeber.beginnDerAufzeichnung)}",
        ).joinToString("   ·   ")

        val zeilen = (1..monat.lengthOfMonth()).map { tag ->
            val datum = monat.atDay(tag)
            val eintrag = daten.eintraege[datum]?.takeUnless { rechner.istVorBeginn(datum) }
            val arbeit = eintrag?.typ == TagesTyp.ARBEIT
            ReportZeile(
                datum = Datumstexte.tagMonat(datum),
                wochentag = Datumstexte.wochentagKurz(datum.dayOfWeek),
                art = eintrag?.typ?.bezeichnung.orEmpty(),
                beginn = if (arbeit) eintrag?.beginn?.let(Datumstexte::uhrzeit).orEmpty() else "",
                ende = if (arbeit) eintrag?.ende?.let(Datumstexte::uhrzeit).orEmpty() else "",
                pause = if (arbeit) z(eintrag.pauseMinuten / 60.0) else "",
                stunden = if (arbeit) z(eintrag.arbeitsStunden) else "",
                tagessaldo = eintrag?.let { rechner.tagessaldo(it) }?.let(::z).orEmpty(),
                notiz = eintrag?.notiz.orEmpty(),
                wochenende = datum.dayOfWeek == DayOfWeek.SATURDAY || datum.dayOfWeek == DayOfWeek.SUNDAY,
            )
        }

        val imMonat = daten.eintraege.values.filter {
            YearMonth.from(it.datum) == monat && !rechner.istVorBeginn(it.datum)
        }
        fun anzahl(typ: TagesTyp) = imMonat.count { it.typ == typ }

        val summen = buildList {
            add("Soll-Stunden" to h(ergebnis.sollStunden))
            add("Ist-Stunden" to h(ergebnis.istStunden))
            add("Saldo Vormonat" to h(ergebnis.saldoVormonat))
            if (ergebnis.bezahlteUeberstunden != 0.0) {
                add("Bezahlte Überstunden" to h(ergebnis.bezahlteUeberstunden))
            }
            add("Saldo" to h(ergebnis.saldo))
            TagesTyp.entries.filter { it.wirkung != Wirkung.KEINE }.forEach { typ ->
                val n = anzahl(typ)
                if (n > 0) add("${typ.bezeichnung} (Tage)" to n.toString())
            }
        }

        return MonatsReport(
            monat = monat,
            titel = titel,
            untertitel = untertitel,
            zeilen = zeilen,
            summen = summen,
            fusszeile = "Erstellt am ${Datumstexte.lang(erstelltAm)} mit Arbeitszeiterfassung",
        )
    }

    /** CSV für Excel (Semikolon getrennt). */
    fun csv(report: MonatsReport): String = buildString {
        fun feld(s: String) = if (s.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else {
            s
        }

        fun zeile(werte: List<String>) {
            append(werte.joinToString(";") { feld(it) }).append("\r\n")
        }
        zeile(listOf(report.titel))
        zeile(listOf(report.untertitel))
        append("\r\n")
        zeile(SPALTEN)
        report.zeilen.forEach {
            zeile(listOf(it.datum, it.wochentag, it.art, it.beginn, it.ende, it.pause, it.stunden, it.tagessaldo, it.notiz))
        }
        append("\r\n")
        report.summen.forEach { (k, v) -> zeile(listOf(k, v)) }
    }
}
