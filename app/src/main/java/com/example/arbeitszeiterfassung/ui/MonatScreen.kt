package com.example.arbeitszeiterfassung.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszeiterfassung.R
import com.example.arbeitszeiterfassung.data.ArbeitszeitRepository
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.ArbeitszeitRechner
import com.example.arbeitszeiterfassung.domain.Datumstexte
import com.example.arbeitszeiterfassung.domain.Monatsergebnis
import com.example.arbeitszeiterfassung.domain.StundenFormat
import com.example.arbeitszeiterfassung.domain.TagesTyp
import com.example.arbeitszeiterfassung.domain.Tageseintrag
import com.example.arbeitszeiterfassung.report.MonatsReportBauer
import com.example.arbeitszeiterfassung.report.ReportExport
import com.example.arbeitszeiterfassung.ui.theme.AppFarben
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonatScreen(
    daten: AppDaten,
    monat: YearMonth,
    repository: ArbeitszeitRepository,
    onMonatWechseln: (YearMonth) -> Unit,
    onEinstellungen: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rechner = remember(daten.arbeitgeber) { ArbeitszeitRechner(daten.arbeitgeber) }
    val ergebnis = remember(daten.arbeitgeber, daten.eintraege, daten.bezahlteUeberstunden, monat) {
        rechner.berechne(monat, daten.eintraege, daten.bezahlteUeberstunden)
    }

    var menueOffen by remember { mutableStateOf(false) }
    var berechnungOffen by rememberSaveable { mutableStateOf(false) }
    var ueberstundenOffen by rememberSaveable { mutableStateOf(false) }
    var bearbeiteterTag by rememberSaveable { mutableStateOf<String?>(null) }

    fun exportieren(pdf: Boolean) {
        scope.launch {
            try {
                val report = MonatsReportBauer.erstellen(daten, monat)
                val datei = withContext(Dispatchers.IO) {
                    if (pdf) ReportExport.pdf(context, report) else ReportExport.csv(context, report)
                }
                ReportExport.teilen(context, datei, if (pdf) "application/pdf" else "text/csv", report.titel)
            } catch (e: Exception) {
                Toast.makeText(context, "Export fehlgeschlagen: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        containerColor = AppFarben.Werktag,
        topBar = {
            TopAppBar(
                title = { Text("Arbeitszeiterfassung") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppFarben.Leiste,
                    titleContentColor = AppFarben.LeisteText,
                    actionIconContentColor = AppFarben.LeisteText,
                ),
                actions = {
                    IconButton(onClick = { exportieren(pdf = true) }) {
                        Icon(painterResource(R.drawable.ic_teilen), contentDescription = "Monatsreport teilen")
                    }
                    IconButton(onClick = onEinstellungen) {
                        Icon(painterResource(R.drawable.ic_werkzeug), contentDescription = "Einstellungen")
                    }
                    Box {
                        IconButton(onClick = { menueOffen = true }) {
                            Icon(painterResource(R.drawable.ic_mehr), contentDescription = "Weitere Optionen")
                        }
                        DropdownMenu(expanded = menueOffen, onDismissRequest = { menueOffen = false }) {
                            DropdownMenuItem(
                                text = { Text("Berechnung") },
                                onClick = { menueOffen = false; berechnungOffen = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Monatsreport als PDF teilen") },
                                onClick = { menueOffen = false; exportieren(pdf = true) },
                            )
                            DropdownMenuItem(
                                text = { Text("Monatsreport als CSV teilen") },
                                onClick = { menueOffen = false; exportieren(pdf = false) },
                            )
                            DropdownMenuItem(
                                text = { Text("Zum aktuellen Monat") },
                                onClick = { menueOffen = false; onMonatWechseln(YearMonth.now()) },
                            )
                            DropdownMenuItem(
                                text = { Text("Einstellungen") },
                                onClick = { menueOffen = false; onEinstellungen() },
                            )
                        }
                    }
                },
            )
        },
    ) { innen ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innen)
        ) {
            Kopfbereich(
                daten = daten,
                monat = monat,
                ergebnis = ergebnis,
                onMonatWechseln = onMonatWechseln,
                onArbeitgeber = onEinstellungen,
                onUeberstunden = { ueberstundenOffen = true },
            )
            if (!daten.eingerichtet) {
                EinrichtungsHinweis(
                    onEinrichten = onEinstellungen,
                    onAusblenden = { repository.einrichtungAbschliessen() },
                )
            }
            Tagesliste(
                daten = daten,
                monat = monat,
                rechner = rechner,
                onTag = { bearbeiteterTag = it.toString() },
                onMonatWechseln = onMonatWechseln,
                modifier = Modifier.weight(1f),
            )
        }
    }

    bearbeiteterTag?.let { iso ->
        val datum = LocalDate.parse(iso)
        val vorhanden = daten.eintraege[datum]
        val arbeitstage = daten.eintraege.values.filter { it.typ == TagesTyp.ARBEIT && it.beginn != null }
        val vorlage = arbeitstage.filter { it.datum < datum }.maxByOrNull { it.datum }
            ?: arbeitstage.maxByOrNull { it.datum }
        TagDialog(
            datum = datum,
            vorhanden = vorhanden,
            vorlage = vorlage,
            tagessoll = daten.arbeitgeber.tagessoll,
            dezimal = daten.anzeige.dezimalformat,
            onAbbrechen = { bearbeiteterTag = null },
            onSpeichern = { repository.eintragSpeichern(it); bearbeiteterTag = null },
            onLoeschen = { repository.eintragLoeschen(datum); bearbeiteterTag = null },
        )
    }

    if (ueberstundenOffen) {
        StundenDialog(
            titel = "Bezahlte Überstunden",
            startwert = ergebnis.bezahlteUeberstunden,
            hinweis = "Im ${Datumstexte.monatJahr(monat)} ausbezahlte Überstunden. Sie werden vom Saldo abgezogen.",
            onAbbrechen = { ueberstundenOffen = false },
            onOk = { repository.bezahlteUeberstundenSetzen(monat, it); ueberstundenOffen = false },
        )
    }

    if (berechnungOffen) {
        BerechnungDialog(
            arbeitgeber = daten.arbeitgeber,
            ergebnis = ergebnis,
            onSchliessen = { berechnungOffen = false },
        )
    }
}

@Composable
private fun Kopfbereich(
    daten: AppDaten,
    monat: YearMonth,
    ergebnis: Monatsergebnis,
    onMonatWechseln: (YearMonth) -> Unit,
    onArbeitgeber: () -> Unit,
    onUeberstunden: () -> Unit,
) {
    val dez = daten.anzeige.dezimalformat
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppFarben.KopfRahmen)
            .padding(5.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Links: Arbeitgeber und Beginn der Aufzeichnung
            Column(
                Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .background(AppFarben.KopfFlaeche)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(AppFarben.KopfTitel)
                        .clickable(onClick = onArbeitgeber)
                        .heightIn(min = 40.dp)
                        .padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        daten.arbeitgeber.name.ifBlank { "Arbeitgeber" },
                        color = AppFarben.Grau,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                    )
                    Icon(
                        painterResource(R.drawable.ic_werkzeug),
                        contentDescription = "Arbeitgeber bearbeiten",
                        tint = AppFarben.Grau,
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                            .size(18.dp),
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        "Beginn der\nAufzeichnung",
                        color = AppFarben.Grau,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        Datumstexte.kurz(daten.arbeitgeber.beginnDerAufzeichnung),
                        color = AppFarben.Grau,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                }
            }
            Spacer(Modifier.width(5.dp))
            // Rechts: Monat und Summen
            Column(
                Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
                    .background(AppFarben.KopfFlaeche)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(AppFarben.KopfTitel)
                        .heightIn(min = 40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onMonatWechseln(monat.minusMonths(1)) }, modifier = Modifier.size(36.dp)) {
                        Icon(painterResource(R.drawable.ic_zurueck_monat), "Vorheriger Monat", tint = AppFarben.Grau)
                    }
                    Text(
                        Datumstexte.monatJahr(monat),
                        color = AppFarben.Grau,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onMonatWechseln(YearMonth.now()) },
                    )
                    IconButton(onClick = { onMonatWechseln(monat.plusMonths(1)) }, modifier = Modifier.size(36.dp)) {
                        Icon(painterResource(R.drawable.ic_weiter_monat), "Nächster Monat", tint = AppFarben.Grau)
                    }
                }
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Wertzeile("Soll-Stunden", StundenFormat.stunden(ergebnis.sollStunden, dez), AppFarben.Soll)
                    Wertzeile("Ist-Stunden", StundenFormat.stunden(ergebnis.istStunden, dez), AppFarben.Text)
                    Wertzeile("S. Vormonat", StundenFormat.stunden(ergebnis.saldoVormonat, dez), AppFarben.Text)
                    Wertzeile(
                        "Saldo",
                        StundenFormat.stunden(ergebnis.saldo, dez),
                        if (ergebnis.saldo < -0.005) AppFarben.Negativ else AppFarben.Text,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .background(AppFarben.KopfFlaeche)
                .clickable(onClick = onUeberstunden)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Bezahlte Überstunden",
                color = AppFarben.Grau,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    StundenFormat.stunden(ergebnis.bezahlteUeberstunden, dez),
                    color = AppFarben.Text,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider(thickness = 1.dp, color = AppFarben.Text)
            }
        }
    }
}

@Composable
private fun Wertzeile(label: String, wert: String, farbe: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = AppFarben.Grau, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
        Text(wert, color = farbe, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
private fun EinrichtungsHinweis(onEinrichten: () -> Unit, onAusblenden: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFDCE1F9))
            .padding(start = 16.dp, end = 8.dp, top = 12.dp)
    ) {
        Text(
            "Willkommen! Lege zuerst in den Einstellungen deine Wochenarbeitszeit, den Beginn der " +
                "Aufzeichnung und einen eventuellen Saldo-Übertrag fest.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.align(Alignment.End)) {
            TextButton(onClick = onAusblenden) { Text("Ausblenden") }
            TextButton(onClick = onEinrichten) { Text("Einrichten") }
        }
    }
}

@Composable
private fun Tagesliste(
    daten: AppDaten,
    monat: YearMonth,
    rechner: ArbeitszeitRechner,
    onTag: (LocalDate) -> Unit,
    onMonatWechseln: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val umgekehrt = daten.anzeige.umgekehrteSortierung
    val tage = remember(monat, umgekehrt) {
        (1..monat.lengthOfMonth()).map { monat.atDay(it) }.let { if (umgekehrt) it.reversed() else it }
    }
    val heute = LocalDate.now()
    val listState = rememberLazyListState()

    // Im aktuellen Monat zu heute springen (einen Tag Kontext davor)
    LaunchedEffect(monat, umgekehrt) {
        val index = tage.indexOf(heute)
        listState.scrollToItem(if (index > 0) index - 1 else 0)
    }

    // Wischen nach links/rechts wechselt den Monat
    val aktuellerMonat by rememberUpdatedState(monat)
    val wechseln by rememberUpdatedState(onMonatWechseln)
    val schwelle = with(LocalDensity.current) { 90.dp.toPx() }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var summe = 0f
                detectHorizontalDragGestures(
                    onDragStart = { summe = 0f },
                    onDragEnd = {
                        if (abs(summe) > schwelle) {
                            wechseln(if (summe > 0) aktuellerMonat.minusMonths(1) else aktuellerMonat.plusMonths(1))
                        }
                        summe = 0f
                    },
                    onDragCancel = { summe = 0f },
                ) { change, betrag ->
                    summe += betrag
                    change.consume()
                }
            },
    ) {
        items(tage, key = { it.toEpochDay() }) { datum ->
            TagesZeile(
                datum = datum,
                eintrag = daten.eintraege[datum],
                rechner = rechner,
                dezimal = daten.anzeige.dezimalformat,
                tagessaldoZeigen = daten.anzeige.erweiterterTagessaldo,
                istHeute = datum == heute,
                onClick = { onTag(datum) },
            )
            HorizontalDivider(thickness = 1.dp, color = AppFarben.Trenner)
        }
    }
}

@Composable
private fun TagesZeile(
    datum: LocalDate,
    eintrag: Tageseintrag?,
    rechner: ArbeitszeitRechner,
    dezimal: Boolean,
    tagessaldoZeigen: Boolean,
    istHeute: Boolean,
    onClick: () -> Unit,
) {
    val vorBeginn = rechner.istVorBeginn(datum)
    val hintergrund = when {
        eintrag?.typ == TagesTyp.FEIERTAG || datum.dayOfWeek == DayOfWeek.SUNDAY -> AppFarben.Sonntag
        datum.dayOfWeek == DayOfWeek.SATURDAY -> AppFarben.Samstag
        else -> AppFarben.Werktag
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(hintergrund)
            .clickable(enabled = !vorBeginn, onClick = onClick)
            .alpha(if (vorBeginn) 0.4f else 1f)
            .heightIn(min = 78.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Markierung für heute
        Box(
            Modifier
                .width(4.dp)
                .height(70.dp)
                .background(if (istHeute) AppFarben.Heute else Color.Transparent)
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 6.dp, top = 6.dp, bottom = 8.dp)
        ) {
            Text(
                Datumstexte.tagLang(datum),
                color = AppFarben.Grau,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            when {
                eintrag == null -> Unit
                eintrag.typ == TagesTyp.ARBEIT -> {
                    val von = eintrag.beginn?.let(Datumstexte::uhrzeit) ?: "--:--"
                    val bis = eintrag.ende?.let(Datumstexte::uhrzeit) ?: "--:--"
                    Text("  $von - $bis", color = AppFarben.Grau, fontSize = 16.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "  ${StundenFormat.stunden(eintrag.pauseMinuten / 60.0, dezimal)} Essens-/Pausenzeiten",
                        color = AppFarben.Grau,
                        fontSize = 15.sp,
                    )
                }
                else -> Text("  ${eintrag.typ.bezeichnung}", color = AppFarben.Grau, fontSize = 16.sp)
            }
            if (!eintrag?.notiz.isNullOrBlank()) {
                Text(
                    "  ${eintrag?.notiz}",
                    color = AppFarben.Grau,
                    fontStyle = FontStyle.Italic,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (eintrag != null) {
            if (eintrag.typ == TagesTyp.ARBEIT) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Text(
                        StundenFormat.stunden(eintrag.arbeitsStunden, dezimal),
                        color = AppFarben.Grau,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                    )
                    val saldo = rechner.tagessaldo(eintrag)
                    if (tagessaldoZeigen && saldo != null) {
                        Text(
                            "(${StundenFormat.zahl(saldo, dezimal)})",
                            color = if (saldo >= -0.005) AppFarben.Positiv else AppFarben.Negativ,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                    }
                }
            }
            Text(
                eintrag.typ.symbol,
                fontSize = 28.sp,
                modifier = Modifier.padding(start = 4.dp, end = 12.dp),
            )
        }
    }
}
