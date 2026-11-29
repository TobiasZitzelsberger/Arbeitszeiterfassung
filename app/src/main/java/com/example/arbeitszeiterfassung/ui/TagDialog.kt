package com.example.arbeitszeiterfassung.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszeiterfassung.domain.Datumstexte
import com.example.arbeitszeiterfassung.domain.StundenFormat
import com.example.arbeitszeiterfassung.domain.TagesTyp
import com.example.arbeitszeiterfassung.domain.Tageseintrag
import com.example.arbeitszeiterfassung.ui.theme.AppFarben
import java.time.LocalDate
import java.time.LocalTime

private enum class Zeitfeld { BEGINN, ENDE }

private val PAUSEN_VORSCHLAEGE = listOf(0, 15, 30, 45, 60)

/**
 * Bearbeiten eines Tages: Art (Arbeit, Urlaub, ...), Beginn, Ende, Pause, Notiz.
 * [vorlage] ist der letzte Arbeitstag; dessen Zeiten werden bei neuen Einträgen vorgeschlagen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagDialog(
    datum: LocalDate,
    vorhanden: Tageseintrag?,
    vorlage: Tageseintrag?,
    tagessoll: Double,
    dezimal: Boolean,
    onAbbrechen: () -> Unit,
    onSpeichern: (Tageseintrag) -> Unit,
    onLoeschen: () -> Unit,
) {
    var typ by rememberSaveable { mutableStateOf(vorhanden?.typ ?: TagesTyp.ARBEIT) }
    var beginn by rememberSaveable { mutableStateOf(vorhanden?.beginn ?: vorlage?.beginn ?: LocalTime.of(8, 0)) }
    var ende by rememberSaveable { mutableStateOf(vorhanden?.ende ?: vorlage?.ende ?: LocalTime.of(16, 0)) }
    var pauseText by rememberSaveable {
        mutableStateOf((vorhanden?.takeIf { it.typ == TagesTyp.ARBEIT } ?: vorlage)?.pauseMinuten?.toString() ?: "0")
    }
    var notiz by rememberSaveable { mutableStateOf(vorhanden?.notiz ?: "") }
    var offenesZeitfeld by rememberSaveable { mutableStateOf<Zeitfeld?>(null) }

    val pause = pauseText.trim().toIntOrNull()
    val entwurf = Tageseintrag(
        datum = datum,
        typ = typ,
        beginn = if (typ == TagesTyp.ARBEIT) beginn else null,
        ende = if (typ == TagesTyp.ARBEIT) ende else null,
        pauseMinuten = if (typ == TagesTyp.ARBEIT) (pause ?: 0) else 0,
        notiz = notiz.trim(),
    )
    val pauseFehler = when {
        typ != TagesTyp.ARBEIT -> null
        pause == null || pause < 0 -> "Bitte Minuten als ganze Zahl eingeben"
        pause > entwurf.bruttoMinuten -> "Pause ist länger als die Arbeitszeit"
        else -> null
    }

    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(Datumstexte.tagLang(datum), fontSize = 20.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagesTyp.entries.forEach { t ->
                        FilterChip(
                            selected = typ == t,
                            onClick = { typ = t },
                            label = { Text("${t.symbol} ${t.bezeichnung}") },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (typ == TagesTyp.ARBEIT) {
                    Row(Modifier.fillMaxWidth()) {
                        ZeitKnopf("Beginn", beginn, Modifier.weight(1f)) { offenesZeitfeld = Zeitfeld.BEGINN }
                        Spacer(Modifier.width(12.dp))
                        ZeitKnopf("Ende", ende, Modifier.weight(1f)) { offenesZeitfeld = Zeitfeld.ENDE }
                    }
                    if (entwurf.ueberMitternacht) {
                        Text(
                            "Ende liegt am Folgetag (Schicht über Mitternacht)",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppFarben.GrauDunkel,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Essens-/Pausenzeiten", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PAUSEN_VORSCHLAEGE.forEach { m ->
                            FilterChip(
                                selected = pause == m,
                                onClick = { pauseText = m.toString() },
                                label = { Text("$m min") },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = pauseText,
                        onValueChange = { pauseText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Pause in Minuten") },
                        singleLine = true,
                        isError = pauseFehler != null,
                        supportingText = { pauseFehler?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (pauseFehler == null) {
                        val saldo = entwurf.arbeitsStunden - tagessoll
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Arbeitszeit: ${StundenFormat.stunden(entwurf.arbeitsStunden, dezimal)}",
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "(${StundenFormat.zahl(saldo, dezimal)})",
                                fontWeight = FontWeight.Bold,
                                color = if (saldo >= 0) AppFarben.Positiv else AppFarben.Negativ,
                            )
                        }
                    }
                } else {
                    Text(typ.erklaerung, style = MaterialTheme.typography.bodyMedium, color = AppFarben.GrauDunkel)
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = notiz,
                    onValueChange = { notiz = it },
                    label = { Text("Notiz (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = pauseFehler == null, onClick = { onSpeichern(entwurf) }) { Text("Speichern") }
        },
        dismissButton = {
            Row {
                if (vorhanden != null) {
                    TextButton(
                        onClick = onLoeschen,
                        colors = ButtonDefaults.textButtonColors(contentColor = AppFarben.Negativ),
                    ) { Text("Löschen") }
                }
                TextButton(onClick = onAbbrechen) { Text("Abbrechen") }
            }
        },
    )

    when (offenesZeitfeld) {
        Zeitfeld.BEGINN -> UhrzeitDialog(
            titel = "Beginn",
            startwert = beginn,
            onAbbrechen = { offenesZeitfeld = null },
            onOk = { beginn = it; offenesZeitfeld = null },
        )
        Zeitfeld.ENDE -> UhrzeitDialog(
            titel = "Ende",
            startwert = ende,
            onAbbrechen = { offenesZeitfeld = null },
            onOk = { ende = it; offenesZeitfeld = null },
        )
        null -> Unit
    }
}

@Composable
private fun ZeitKnopf(beschriftung: String, zeit: LocalTime, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(beschriftung, style = MaterialTheme.typography.labelSmall)
            Text(Datumstexte.uhrzeit(zeit), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
