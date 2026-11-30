package com.example.arbeitszeiterfassung.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszeiterfassung.domain.Arbeitgeber
import com.example.arbeitszeiterfassung.domain.Datumstexte
import com.example.arbeitszeiterfassung.domain.Monatsergebnis
import com.example.arbeitszeiterfassung.ui.theme.AppFarben
import java.util.Locale

/** Nachbau des Dialogs "Berechnung", ergänzt um die Rechnung des angezeigten Monats. */
@Composable
fun BerechnungDialog(
    arbeitgeber: Arbeitgeber,
    ergebnis: Monatsergebnis,
    onSchliessen: () -> Unit,
) {
    fun z(wert: Double) = String.format(Locale.getDefault(), "%.2f", wert)
    val teiler = arbeitgeber.tageProWoche

    AlertDialog(
        onDismissRequest = onSchliessen,
        containerColor = AppFarben.Dialog,
        title = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Berechnung", color = AppFarben.Grau, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                Text(
                    "(wenn Abwesenheiten von Sollstunden abgezogen werden)",
                    color = AppFarben.Grau,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Ueberschrift("Ermittlung der effektiven Arbeitstage")
                Text("Arbeitstage =", color = AppFarben.GrauDunkel)
                Formel("Kalendertage − Abwesenheitstage\n(Krank)")

                Ueberschrift("Ermittlung der Sollstunden eines Monats")
                Text("Sollstunden =", color = AppFarben.GrauDunkel)
                Formel("((Arbeitstage : 7) × Wochenarbeitszeit)\n− Bezahlte Abwesenheit\n(Feiertag, Urlaub, Sonderurlaub)")
                Text("Bezahlte Abwesenheit =", color = AppFarben.GrauDunkel)
                Formel("(Wochenarbeitszeit : $teiler) × Tage")

                Ueberschrift("Ermittlung des Saldos")
                Formel("Ist-Stunden − Sollstunden\n+ Saldo Vormonat\n− bezahlte Überstunden")

                if (!ergebnis.vorBeginn) {
                    val woche = arbeitgeber.wochenarbeitszeit
                    val anteil = ergebnis.arbeitstage / 7.0 * woche
                    val abzug = arbeitgeber.tagessoll * ergebnis.bezahlteAbwesenheitstage

                    Ueberschrift("Rechnung für ${Datumstexte.monatJahr(ergebnis.monat)}")
                    Wert("Kalendertage:", ergebnis.kalendertage.toString())
                    if (ergebnis.kalendertage != ergebnis.monat.lengthOfMonth()) {
                        Text(
                            "(ab Beginn der Aufzeichnung am ${Datumstexte.lang(arbeitgeber.beginnDerAufzeichnung)})",
                            color = AppFarben.Grau,
                            fontSize = 13.sp,
                        )
                    }
                    Wert("Abwesenheitstage:", ergebnis.abwesenheitstage.toString())
                    Wert("Bezahlte Abwesenheit:", ergebnis.bezahlteAbwesenheitstage.toString())
                    Wert("Wochenarbeitsstunden:", z(woche))
                    Spacer(Modifier.height(8.dp))
                    Rechnung(
                        "Arbeitstage = ${ergebnis.kalendertage} − ${ergebnis.abwesenheitstage} = ${ergebnis.arbeitstage}",
                    )
                    Rechnung(
                        "Sollstunden = ((${ergebnis.arbeitstage} : 7) × ${z(woche)})\n" +
                            "     − ((${z(woche)} : $teiler) × ${ergebnis.bezahlteAbwesenheitstage})",
                    )
                    Rechnung("Sollstunden = ${z(anteil)} − ${z(abzug)} = ${z(ergebnis.sollStunden)}")
                    Rechnung(
                        "Saldo = ${z(ergebnis.istStunden)} − ${z(ergebnis.sollStunden)}\n" +
                            "     + ${z(ergebnis.saldoVormonat)} − ${z(ergebnis.bezahlteUeberstunden)}" +
                            " = ${z(ergebnis.saldo)}",
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onSchliessen) { Text("Schließen") } },
    )
}

@Composable
private fun Ueberschrift(text: String) {
    Text(
        text,
        color = AppFarben.Grau,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun Formel(text: String) {
    Text(
        text,
        color = AppFarben.GrauDunkel,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    )
}

@Composable
private fun Wert(label: String, wert: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = AppFarben.GrauDunkel, modifier = Modifier.weight(1f))
        Text(wert, color = AppFarben.GrauDunkel, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Rechnung(text: String) {
    Text(
        text,
        color = AppFarben.GrauDunkel,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}
