package com.example.arbeitszeiterfassung.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import com.example.arbeitszeiterfassung.domain.Anzeigeoptionen
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.Arbeitgeber
import com.example.arbeitszeiterfassung.domain.Tageseintrag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private const val TAG = "Arbeitszeit"

/** Liest und schreibt die Daten als JSON-Datei im App-Speicher (ausfallsicher per AtomicFile). */
class DatenSpeicher(context: Context) {
    private val verzeichnis: File = context.filesDir
    private val datei = AtomicFile(File(verzeichnis, "arbeitszeit.json"))

    fun laden(): AppDaten {
        if (!datei.baseFile.exists()) return AppDaten.neu()
        return try {
            JsonCodec.fromJson(String(datei.readFully(), Charsets.UTF_8))
        } catch (e: Exception) {
            // Kaputte Datei nicht überschreiben, sondern beiseitelegen
            Log.e(TAG, "Daten konnten nicht gelesen werden", e)
            val zeit = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
            datei.baseFile.copyTo(File(verzeichnis, "arbeitszeit-defekt-$zeit.json"), overwrite = true)
            AppDaten.neu()
        }
    }

    fun speichern(daten: AppDaten) {
        val bytes = JsonCodec.toJson(daten).toByteArray(Charsets.UTF_8)
        val out = datei.startWrite()
        try {
            out.write(bytes)
            datei.finishWrite(out)
        } catch (e: Exception) {
            datei.failWrite(out)
            throw e
        }
    }
}

/** Zentrale Datenquelle: hält den aktuellen Stand und speichert jede Änderung sofort. */
class ArbeitszeitRepository(private val speicher: DatenSpeicher) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val schreibSperre = Mutex()

    private val _daten = MutableStateFlow(speicher.laden())
    val daten: StateFlow<AppDaten> = _daten.asStateFlow()

    private fun aendern(transform: (AppDaten) -> AppDaten) {
        _daten.update(transform)
        scope.launch {
            schreibSperre.withLock {
                try {
                    speicher.speichern(_daten.value)
                } catch (e: Exception) {
                    Log.e(TAG, "Speichern fehlgeschlagen", e)
                }
            }
        }
    }

    fun eintragSpeichern(eintrag: Tageseintrag) =
        aendern { it.copy(eintraege = it.eintraege + (eintrag.datum to eintrag)) }

    fun eintragLoeschen(datum: LocalDate) =
        aendern { it.copy(eintraege = it.eintraege - datum) }

    fun bezahlteUeberstundenSetzen(monat: YearMonth, stunden: Double) = aendern {
        val neu = if (stunden == 0.0) it.bezahlteUeberstunden - monat
        else it.bezahlteUeberstunden + (monat to stunden)
        it.copy(bezahlteUeberstunden = neu)
    }

    fun arbeitgeberSetzen(arbeitgeber: Arbeitgeber) =
        aendern { it.copy(arbeitgeber = arbeitgeber, eingerichtet = true) }

    fun anzeigeSetzen(anzeige: Anzeigeoptionen) =
        aendern { it.copy(anzeige = anzeige) }

    fun einrichtungAbschliessen() =
        aendern { it.copy(eingerichtet = true) }

    fun zuletztAngezeigtSetzen(monat: YearMonth) {
        if (_daten.value.zuletztAngezeigt != monat) aendern { it.copy(zuletztAngezeigt = monat) }
    }

    /** Kompletter Datenstand als JSON (für die Sicherung). */
    fun exportieren(): String = JsonCodec.toJson(_daten.value)

    /** Ersetzt alle Daten durch die Sicherung. @throws UngueltigeDatenException */
    fun importieren(json: String) {
        val neu = JsonCodec.fromJson(json)
        aendern { neu }
    }
}
