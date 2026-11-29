package com.example.arbeitszeiterfassung.data

import com.example.arbeitszeiterfassung.domain.Anzeigeoptionen
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.Arbeitgeber
import com.example.arbeitszeiterfassung.domain.Programmansicht
import com.example.arbeitszeiterfassung.domain.TagesTyp
import com.example.arbeitszeiterfassung.domain.Tageseintrag
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeParseException

/**
 * Speicherformat der App (auch für Sicherungsdateien).
 * Lesbares JSON, damit die Daten nie wieder in einer App "gefangen" sind.
 */
object JsonCodec {
    const val VERSION = 1
    private const val FORMAT = "arbeitszeiterfassung"

    fun toJson(daten: AppDaten): String {
        val a = daten.arbeitgeber
        val o = daten.anzeige
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("eingerichtet", daten.eingerichtet)
            .put(
                "arbeitgeber", JSONObject()
                    .put("name", a.name)
                    .put("wochenarbeitszeit", a.wochenarbeitszeit)
                    .put("tageProWoche", a.tageProWoche)
                    .put("beginnDerAufzeichnung", a.beginnDerAufzeichnung.toString())
                    .put("startSaldo", a.startSaldo)
            )
            .put(
                "anzeige", JSONObject()
                    .put("vollerName", o.vollerName)
                    .put("programmansicht", o.programmansicht.name)
                    .put("erweiterterTagessaldo", o.erweiterterTagessaldo)
                    .put("dezimalformat", o.dezimalformat)
                    .put("umgekehrteSortierung", o.umgekehrteSortierung)
            )

        daten.zuletztAngezeigt?.let { root.put("zuletztAngezeigt", it.toString()) }

        val ueberstunden = JSONObject()
        daten.bezahlteUeberstunden.toSortedMap().forEach { (monat, wert) ->
            ueberstunden.put(monat.toString(), wert)
        }
        root.put("bezahlteUeberstunden", ueberstunden)

        val liste = JSONArray()
        daten.eintraege.values.sortedBy { it.datum }.forEach { e ->
            val j = JSONObject()
                .put("datum", e.datum.toString())
                .put("typ", e.typ.name)
            e.beginn?.let { j.put("beginn", it.toString()) }
            e.ende?.let { j.put("ende", it.toString()) }
            if (e.pauseMinuten != 0) j.put("pauseMinuten", e.pauseMinuten)
            if (e.notiz.isNotEmpty()) j.put("notiz", e.notiz)
            liste.put(j)
        }
        root.put("eintraege", liste)

        return root.toString(2)
    }

    /** @throws UngueltigeDatenException wenn die Datei kein gültiger Datenstand ist. */
    fun fromJson(text: String): AppDaten {
        try {
            val root = JSONObject(text)
            if (root.optString("format") != FORMAT) {
                throw UngueltigeDatenException("Keine Sicherungsdatei der Arbeitszeiterfassung")
            }
            val version = root.optInt("version", 0)
            if (version > VERSION) {
                throw UngueltigeDatenException("Die Datei stammt aus einer neueren App-Version ($version)")
            }

            val a = root.getJSONObject("arbeitgeber")
            val arbeitgeber = Arbeitgeber(
                name = a.optString("name", ""),
                wochenarbeitszeit = a.optDouble("wochenarbeitszeit", 40.0),
                tageProWoche = a.optInt("tageProWoche", 5),
                beginnDerAufzeichnung = LocalDate.parse(a.getString("beginnDerAufzeichnung")),
                startSaldo = a.optDouble("startSaldo", 0.0),
            )

            val o = root.optJSONObject("anzeige") ?: JSONObject()
            val standard = Anzeigeoptionen()
            val anzeige = Anzeigeoptionen(
                vollerName = o.optString("vollerName", standard.vollerName),
                programmansicht = enumOder(o.optString("programmansicht"), standard.programmansicht),
                erweiterterTagessaldo = o.optBoolean("erweiterterTagessaldo", standard.erweiterterTagessaldo),
                dezimalformat = o.optBoolean("dezimalformat", standard.dezimalformat),
                umgekehrteSortierung = o.optBoolean("umgekehrteSortierung", standard.umgekehrteSortierung),
            )

            val ueberstunden = mutableMapOf<YearMonth, Double>()
            root.optJSONObject("bezahlteUeberstunden")?.let { u ->
                val keys = u.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    ueberstunden[YearMonth.parse(key)] = u.getDouble(key)
                }
            }

            val eintraege = mutableMapOf<LocalDate, Tageseintrag>()
            val liste = root.optJSONArray("eintraege") ?: JSONArray()
            for (i in 0 until liste.length()) {
                val j = liste.getJSONObject(i)
                val datum = LocalDate.parse(j.getString("datum"))
                eintraege[datum] = Tageseintrag(
                    datum = datum,
                    typ = enumOder(j.optString("typ"), TagesTyp.ARBEIT),
                    beginn = j.optString("beginn", "").takeIf { it.isNotEmpty() }?.let(LocalTime::parse),
                    ende = j.optString("ende", "").takeIf { it.isNotEmpty() }?.let(LocalTime::parse),
                    pauseMinuten = j.optInt("pauseMinuten", 0),
                    notiz = j.optString("notiz", ""),
                )
            }

            return AppDaten(
                arbeitgeber = arbeitgeber,
                anzeige = anzeige,
                eintraege = eintraege,
                bezahlteUeberstunden = ueberstunden,
                zuletztAngezeigt = root.optString("zuletztAngezeigt", "")
                    .takeIf { it.isNotEmpty() }?.let(YearMonth::parse),
                eingerichtet = root.optBoolean("eingerichtet", true),
            )
        } catch (e: JSONException) {
            throw UngueltigeDatenException("Datei ist beschädigt: ${e.message}", e)
        } catch (e: DateTimeParseException) {
            throw UngueltigeDatenException("Ungültiges Datum in der Datei: ${e.parsedString}", e)
        }
    }

    private inline fun <reified T : Enum<T>> enumOder(name: String?, standard: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: standard
}

class UngueltigeDatenException(message: String, cause: Throwable? = null) : Exception(message, cause)
