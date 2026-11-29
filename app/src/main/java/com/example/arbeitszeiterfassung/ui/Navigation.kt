package com.example.arbeitszeiterfassung.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.arbeitszeiterfassung.data.ArbeitszeitRepository
import com.example.arbeitszeiterfassung.domain.AppDaten
import com.example.arbeitszeiterfassung.domain.Programmansicht
import java.time.YearMonth

private enum class Bildschirm { MONAT, EINSTELLUNGEN }

@Composable
fun ArbeitszeitNavigation(repository: ArbeitszeitRepository) {
    val daten by repository.daten.collectAsState()
    var bildschirm by rememberSaveable { mutableStateOf(Bildschirm.MONAT) }
    var monatText by rememberSaveable { mutableStateOf(startMonat(daten).toString()) }
    val monat = remember(monatText) { YearMonth.parse(monatText) }

    when (bildschirm) {
        Bildschirm.MONAT -> MonatScreen(
            daten = daten,
            monat = monat,
            repository = repository,
            onMonatWechseln = { neu ->
                monatText = neu.toString()
                repository.zuletztAngezeigtSetzen(neu)
            },
            onEinstellungen = { bildschirm = Bildschirm.EINSTELLUNGEN },
        )

        Bildschirm.EINSTELLUNGEN -> {
            BackHandler { bildschirm = Bildschirm.MONAT }
            EinstellungenScreen(
                daten = daten,
                repository = repository,
                onZurueck = { bildschirm = Bildschirm.MONAT },
            )
        }
    }
}

private fun startMonat(daten: AppDaten): YearMonth =
    if (daten.anzeige.programmansicht == Programmansicht.LETZTER_MONAT && daten.zuletztAngezeigt != null) {
        daten.zuletztAngezeigt
    } else {
        YearMonth.now()
    }
