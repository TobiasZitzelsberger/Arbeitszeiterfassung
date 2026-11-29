package com.example.arbeitszeiterfassung.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.arbeitszeiterfassung.domain.StundenFormat
import java.time.LocalDate
import java.time.LocalTime

/** Eingabe einer Stundenzahl (Komma oder Punkt, auch "1:30"). */
@Composable
fun StundenDialog(
    titel: String,
    startwert: Double,
    hinweis: String? = null,
    erlaubeNegativ: Boolean = false,
    onAbbrechen: () -> Unit,
    onOk: (Double) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(StundenFormat.eingabe(startwert)) }
    val wert = StundenFormat.parse(text)
    val gueltig = wert != null && (erlaubeNegativ || wert >= 0)
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(titel) },
        text = {
            Column {
                if (hinweis != null) {
                    Text(hinweis, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.padding(top = 12.dp))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    suffix = { Text("h") },
                    isError = !gueltig,
                    supportingText = { if (!gueltig) Text("Bitte eine gültige Zahl eingeben, z. B. 20,5") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (erlaubeNegativ) KeyboardType.Text else KeyboardType.Decimal,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = gueltig, onClick = { wert?.let(onOk) }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text("Abbrechen") } },
    )
}

@Composable
fun GanzzahlDialog(
    titel: String,
    startwert: Int,
    bereich: IntRange,
    hinweis: String? = null,
    onAbbrechen: () -> Unit,
    onOk: (Int) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(startwert.toString()) }
    val wert = text.trim().toIntOrNull()?.takeIf { it in bereich }
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(titel) },
        text = {
            Column {
                if (hinweis != null) {
                    Text(hinweis, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.padding(top = 12.dp))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = wert == null,
                    supportingText = { if (wert == null) Text("Erlaubt: ${bereich.first} bis ${bereich.last}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(enabled = wert != null, onClick = { wert?.let(onOk) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text("Abbrechen") } },
    )
}

@Composable
fun TextDialog(
    titel: String,
    startwert: String,
    hinweis: String? = null,
    onAbbrechen: () -> Unit,
    onOk: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(startwert) }
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(titel) },
        text = {
            Column {
                if (hinweis != null) {
                    Text(hinweis, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.padding(top = 12.dp))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onOk(text.trim()) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text("Abbrechen") } },
    )
}

@Composable
fun <T> AuswahlDialog(
    titel: String,
    optionen: List<T>,
    ausgewaehlt: T,
    bezeichnung: (T) -> String,
    onAbbrechen: () -> Unit,
    onAuswahl: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(titel) },
        text = {
            Column {
                optionen.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAuswahl(option) }
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(selected = option == ausgewaehlt, onClick = { onAuswahl(option) })
                        Text(bezeichnung(option))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onAbbrechen) { Text("Abbrechen") } },
    )
}

@Composable
fun BestaetigenDialog(
    titel: String,
    text: String,
    bestaetigen: String,
    onAbbrechen: () -> Unit,
    onBestaetigen: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(titel) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onBestaetigen) { Text(bestaetigen) } },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text("Abbrechen") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UhrzeitDialog(
    titel: String,
    startwert: LocalTime,
    onAbbrechen: () -> Unit,
    onOk: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = startwert.hour,
        initialMinute = startwert.minute,
        is24Hour = true,
    )
    var tastatur by rememberSaveable { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onAbbrechen,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    titel,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                )
                if (tastatur) TimeInput(state = state) else TimePicker(state = state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { tastatur = !tastatur }) {
                        Text(if (tastatur) "Uhr" else "Tastatur")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onAbbrechen) { Text("Abbrechen") }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = { onOk(LocalTime.of(state.hour, state.minute)) }) { Text("OK") }
                }
            }
        }
    }
}

private const val MILLIS_PRO_TAG = 24L * 60 * 60 * 1000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatumDialog(
    startwert: LocalDate,
    onAbbrechen: () -> Unit,
    onOk: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = startwert.toEpochDay() * MILLIS_PRO_TAG)
    DatePickerDialog(
        onDismissRequest = onAbbrechen,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    state.selectedDateMillis?.let { onOk(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PRO_TAG))) }
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text("Abbrechen") } },
    ) {
        DatePicker(state = state)
    }
}
