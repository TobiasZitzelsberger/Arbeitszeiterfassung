package com.example.arbeitszeiterfassung.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszeiterfassung.R
import com.example.arbeitszeiterfassung.data.ArbeitszeitRepository
import com.example.arbeitszeiterfassung.data.JsonCodec
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.Datumstexte
import com.example.arbeitszeiterfassung.domain.Programmansicht
import com.example.arbeitszeiterfassung.domain.StundenFormat
import com.example.arbeitszeiterfassung.ui.theme.AppFarben
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class EinstellungsDialog { NAME, ANSICHT, ARBEITGEBER, WOCHE, TAGE, BEGINN, UEBERTRAG }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EinstellungenScreen(
    daten: AppDaten,
    repository: ArbeitszeitRepository,
    onZurueck: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by rememberSaveable { mutableStateOf<EinstellungsDialog?>(null) }
    var wiederherstellen by remember { mutableStateOf<String?>(null) }
    val a = daten.arbeitgeber
    val o = daten.anzeige
    fun h(wert: Double) = StundenFormat.stunden(wert, o.dezimalformat)
    fun meldung(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val sichernLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = repository.exportieren()
        scope.launch {
            val ergebnis = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("Datei konnte nicht geöffnet werden")
                    stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
            }
            ergebnis
                .onSuccess { meldung("Daten gesichert") }
                .onFailure { meldung("Sichern fehlgeschlagen: ${it.message}") }
        }
    }

    val ladenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ergebnis = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("Datei konnte nicht geöffnet werden")
                    val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
                    JsonCodec.fromJson(text) // nur prüfen
                    text
                }
            }
            ergebnis
                .onSuccess { wiederherstellen = it }
                .onFailure { meldung("Wiederherstellen nicht möglich: ${it.message}") }
        }
    }

    Scaffold(
        containerColor = Color(0xFFE6E6E8),
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onZurueck) {
                        Icon(painterResource(R.drawable.ic_pfeil_zurueck), contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppFarben.Leiste,
                    titleContentColor = AppFarben.LeisteText,
                    navigationIconContentColor = AppFarben.LeisteText,
                ),
            )
        },
    ) { innen ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innen)
                .verticalScroll(rememberScrollState())
        ) {
            Abschnitt("Allgemeines")
            Eintrag(
                titel = "Ihr Vor- und Nachname",
                text = "Erscheint im Titel des Monatsreports.",
                wert = o.vollerName.ifBlank { "nicht festgelegt" },
            ) { dialog = EinstellungsDialog.NAME }
            Eintrag("Bevorzugte Programmansicht", o.programmansicht.bezeichnung) {
                dialog = EinstellungsDialog.ANSICHT
            }
            Schalter(
                titel = "Erweiterter Tagessaldo in der Monatsansicht",
                text = "Die Differenz von Arbeitszeit und Sollstunden wird unter dem Tagessaldo angezeigt.",
                an = o.erweiterterTagessaldo,
            ) { repository.anzeigeSetzen(o.copy(erweiterterTagessaldo = it)) }
            Schalter(
                titel = "Dezimalformat der Stundenanzeige",
                text = "170,50 h anstatt 170:30",
                an = o.dezimalformat,
            ) { repository.anzeigeSetzen(o.copy(dezimalformat = it)) }
            Schalter(
                titel = "Umgekehrte Sortierung der Tagesliste",
                text = if (o.umgekehrteSortierung) "Letzter Tag am Listenanfang" else "Tag 1 am Listenanfang",
                an = o.umgekehrteSortierung,
            ) { repository.anzeigeSetzen(o.copy(umgekehrteSortierung = it)) }
            Eintrag(
                titel = "Dezimaltrennzeichen",
                text = "Wird von den Systemeinstellungen übernommen.",
                aktiv = false,
            )

            Abschnitt("Arbeitgeber")
            Eintrag("Name des Arbeitgebers", a.name.ifBlank { "nicht festgelegt" }) {
                dialog = EinstellungsDialog.ARBEITGEBER
            }
            Eintrag("Wochenarbeitszeit", h(a.wochenarbeitszeit)) { dialog = EinstellungsDialog.WOCHE }
            Eintrag(
                titel = "Arbeitstage pro Woche",
                text = "Tagessoll ${h(a.tagessoll)} – wird bei Feiertagen und beim Tagessaldo verwendet.",
                wert = a.tageProWoche.toString(),
            ) { dialog = EinstellungsDialog.TAGE }
            Eintrag(
                titel = "Beginn der Aufzeichnung",
                text = "Ab diesem Tag werden Sollstunden berechnet.",
                wert = Datumstexte.lang(a.beginnDerAufzeichnung),
            ) { dialog = EinstellungsDialog.BEGINN }
            Eintrag(
                titel = "Saldo-Übertrag",
                text = "Saldo vor Beginn der Aufzeichnung, z. B. aus der alten App.",
                wert = h(a.startSaldo),
            ) { dialog = EinstellungsDialog.UEBERTRAG }

            Abschnitt("Daten")
            Eintrag(
                titel = "Daten sichern",
                text = "Alle Einträge und Einstellungen als Datei speichern, z. B. in Google Drive.",
            ) { sichernLauncher.launch("arbeitszeit-sicherung-${LocalDate.now()}.json") }
            Eintrag(
                titel = "Daten wiederherstellen",
                text = "Sicherungsdatei laden. Ersetzt alle aktuellen Daten.",
            ) { ladenLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
        }
    }

    when (dialog) {
        EinstellungsDialog.NAME -> TextDialog(
            titel = "Ihr Vor- und Nachname",
            startwert = o.vollerName,
            onAbbrechen = { dialog = null },
            onOk = { repository.anzeigeSetzen(o.copy(vollerName = it)); dialog = null },
        )
        EinstellungsDialog.ANSICHT -> AuswahlDialog(
            titel = "Bevorzugte Programmansicht",
            optionen = Programmansicht.entries,
            ausgewaehlt = o.programmansicht,
            bezeichnung = { it.bezeichnung },
            onAbbrechen = { dialog = null },
            onAuswahl = { repository.anzeigeSetzen(o.copy(programmansicht = it)); dialog = null },
        )
        EinstellungsDialog.ARBEITGEBER -> TextDialog(
            titel = "Name des Arbeitgebers",
            startwert = a.name,
            onAbbrechen = { dialog = null },
            onOk = { repository.arbeitgeberSetzen(a.copy(name = it)); dialog = null },
        )
        EinstellungsDialog.WOCHE -> StundenDialog(
            titel = "Wochenarbeitszeit",
            startwert = a.wochenarbeitszeit,
            hinweis = "Vertragliche Stunden pro Woche. Eine Änderung wirkt sich auf alle Monate aus.",
            onAbbrechen = { dialog = null },
            onOk = { repository.arbeitgeberSetzen(a.copy(wochenarbeitszeit = it)); dialog = null },
        )
        EinstellungsDialog.TAGE -> GanzzahlDialog(
            titel = "Arbeitstage pro Woche",
            startwert = a.tageProWoche,
            bereich = 1..7,
            hinweis = "Tagessoll = Wochenarbeitszeit ÷ Arbeitstage. Die alte App rechnete mit 5.",
            onAbbrechen = { dialog = null },
            onOk = { repository.arbeitgeberSetzen(a.copy(tageProWoche = it)); dialog = null },
        )
        EinstellungsDialog.BEGINN -> DatumDialog(
            startwert = a.beginnDerAufzeichnung,
            onAbbrechen = { dialog = null },
            onOk = { repository.arbeitgeberSetzen(a.copy(beginnDerAufzeichnung = it)); dialog = null },
        )
        EinstellungsDialog.UEBERTRAG -> StundenDialog(
            titel = "Saldo-Übertrag",
            startwert = a.startSaldo,
            hinweis = "Überstunden (positiv) oder Minusstunden (negativ) vor Beginn der Aufzeichnung.",
            erlaubeNegativ = true,
            onAbbrechen = { dialog = null },
            onOk = { repository.arbeitgeberSetzen(a.copy(startSaldo = it)); dialog = null },
        )
        null -> Unit
    }

    wiederherstellen?.let { json ->
        BestaetigenDialog(
            titel = "Daten wiederherstellen?",
            text = "Alle aktuellen Einträge und Einstellungen werden durch die Sicherung ersetzt.",
            bestaetigen = "Wiederherstellen",
            onAbbrechen = { wiederherstellen = null },
            onBestaetigen = {
                wiederherstellen = null
                runCatching { repository.importieren(json) }
                    .onSuccess { meldung("Daten wiederhergestellt") }
                    .onFailure { meldung("Wiederherstellen fehlgeschlagen: ${it.message}") }
            },
        )
    }
}

@Composable
private fun Abschnitt(titel: String) {
    Text(
        titel,
        color = AppFarben.Akzent,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp),
    )
}

@Composable
private fun Eintrag(
    titel: String,
    text: String? = null,
    wert: String? = null,
    aktiv: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFEAEAEC))
            .clickable(enabled = aktiv && onClick != null) { onClick?.invoke() }
            .alpha(if (aktiv) 1f else 0.6f)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(titel, fontSize = 18.sp, color = AppFarben.Text)
        if (text != null) Text(text, fontSize = 15.sp, color = AppFarben.GrauDunkel)
        if (wert != null) {
            Text(
                wert,
                fontSize = 16.sp,
                color = AppFarben.Text,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    HorizontalDivider(thickness = 1.dp, color = Color(0xFFD8D8DC))
}

/** Zeile mit Checkbox wie in der alten App. Die ganze Zeile ist antippbar. */
@Composable
private fun Schalter(titel: String, text: String, an: Boolean, onAendern: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFEAEAEC))
            .clickable { onAendern(!an) }
            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titel, fontSize = 18.sp, color = AppFarben.Text)
            Text(text, fontSize = 15.sp, color = AppFarben.GrauDunkel)
        }
        Checkbox(checked = an, onCheckedChange = onAendern)
    }
    HorizontalDivider(thickness = 1.dp, color = Color(0xFFD8D8DC))
}
