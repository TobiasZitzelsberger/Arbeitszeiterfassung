# Arbeitszeiterfassung

Persönliche Arbeitszeiterfassung für Android. Nachbau einer älteren App, deren Berechnung über einen inzwischen abgeschalteten Server lief. Diese Version rechnet komplett lokal und braucht kein Internet.

| Monatsansicht | Tag bearbeiten | Berechnung | Einstellungen |
|---|---|---|---|
| ![Monatsansicht](docs/screenshots/monatsansicht.png) | ![Tag bearbeiten](docs/screenshots/tag-bearbeiten.png) | ![Berechnung](docs/screenshots/berechnung.png) | ![Einstellungen](docs/screenshots/einstellungen.png) |

<sub>Screenshots mit Beispieldaten aus dem automatischen Emulator-Test.</sub>

## Funktionen

- **Monatsansicht**: Arbeitgeber, Beginn der Aufzeichnung, Soll-Stunden, Ist-Stunden, Saldo Vormonat, Saldo und bezahlte Überstunden. Darunter alle Tage des Monats mit Arbeitszeit, Pause und Tagessaldo.
- **Monat wechseln**: Pfeile neben dem Monatsnamen oder nach links/rechts wischen. Tippen auf den Monatsnamen springt zum aktuellen Monat.
- **Tag bearbeiten**: Tag antippen. Arten: Arbeit (Beginn, Ende, Pause), Urlaub, Krank, Feiertag, Sonderurlaub. Schichten über Mitternacht werden erkannt.
- **Monatsreport**: als PDF oder CSV (für Excel) teilen, z. B. per Mail oder WhatsApp.
- **Datensicherung**: alle Daten als JSON-Datei sichern und wiederherstellen (Einstellungen → Daten).

## Berechnung

Wie in der ursprünglichen App („wenn Abwesenheiten von Sollstunden abgezogen werden“):

```
Arbeitstage = Kalendertage − Abwesenheitstage (Krank)
Sollstunden = (Arbeitstage ÷ 7) × Wochenarbeitszeit
              − (Wochenarbeitszeit ÷ 5) × bezahlte Abwesenheitstage (Feiertag, Urlaub, Sonderurlaub)
Saldo       = Ist-Stunden − Sollstunden + Saldo Vormonat − bezahlte Überstunden
Tagessaldo  = Arbeitszeit des Tages − Wochenarbeitszeit ÷ 5
```

Beispiel Oktober 2026 bei 20 h/Woche und einem Feiertag:
`(31 ÷ 7) × 20 − (20 ÷ 5) × 1 = 84,57 h`

**Urlaub** zieht pro Tag das Tagessoll ab (Wochenarbeitszeit ÷ Arbeitstage pro Woche). Urlaub deshalb nur an Tagen eintragen, an denen du sonst arbeiten würdest: Bei einer 5-Tage-Woche ergeben 5 Urlaubstage genau die Wochenarbeitszeit.

**Krankheit** zählt wie in der alten App pro *Kalendertag* (Wochenarbeitszeit ÷ 7). Für eine ganze Krankheitswoche daher auch Samstag und Sonntag eintragen.

Die Sollstunden zählen ab dem eingestellten „Beginn der Aufzeichnung“. Ein Saldo aus der Zeit davor kann als „Saldo-Übertrag“ eingetragen werden. Der Teiler 5 lässt sich unter „Arbeitstage pro Woche“ ändern.

## App installieren

**Aus Android Studio:** Projekt öffnen, Handy per USB verbinden (USB-Debugging an), auf ▶ klicken.

**Ohne Android Studio:** Bei jedem Push baut GitHub automatisch eine APK. Auf GitHub unter **Actions** den neuesten erfolgreichen Lauf öffnen und unten bei *Artifacts* `arbeitszeiterfassung-debug-apk` herunterladen. Die ZIP-Datei entpacken, die APK aufs Handy kopieren und öffnen (Installation aus unbekannten Quellen erlauben).

## Projektaufbau

```
app/src/main/java/com/example/arbeitszeiterfassung/
├── domain/   Datenmodell, Rechenkern (ArbeitszeitRechner), Formate
├── data/     Speicherung als JSON (JsonCodec, ArbeitszeitRepository)
├── report/   Monatsreport als PDF/CSV
└── ui/       Compose-Oberfläche (Monatsansicht, Tag-Dialog, Einstellungen, Berechnung)
```

Tests: `./gradlew testDebugUnitTest`

## Automatische Prüfungen (GitHub Actions)

- `android.yml`: baut bei jedem Push die Debug-APK und führt die Unit-Tests aus.
- `screenshots.yml`: läuft nur, wenn die Commit-Nachricht `[screenshots]` enthält. Startet die App im Emulator mit Beispieldaten und legt Screenshots, den PDF-Report und die gespeicherte Datei im Branch `ci-screenshots` ab.
