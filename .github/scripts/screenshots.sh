#!/usr/bin/env bash
# Klickt sich im Emulator durch die App und speichert Screenshots in ./screenshots
set -uo pipefail

PKG=com.example.arbeitszeiterfassung
OUT=screenshots
mkdir -p "$OUT"

shot() { sleep 1.5; adb exec-out screencap -p > "$OUT/$1.png"; echo "Screenshot $1"; }

tippe() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml > /dev/null 2>&1
  local pos
  if pos=$(python3 .github/scripts/finde.py /tmp/ui.xml "$1"); then
    adb shell input tap $pos
    sleep 1.5
  else
    echo "WARNUNG: '$1' nicht gefunden"
    cp /tmp/ui.xml "$OUT/ui-fehlt-$(echo "$1" | tr -c 'a-zA-Z0-9' '_').xml"
  fi
}

# Scrollt langsam nach unten, bis das Element sichtbar ist, und tippt es an
suche_und_tippe() {
  for i in 1 2 3 4 5 6 7 8; do
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    adb pull /sdcard/ui.xml /tmp/ui.xml > /dev/null 2>&1
    if pos=$(python3 .github/scripts/finde.py /tmp/ui.xml "$1" 2>/dev/null); then
      adb shell input tap $pos
      sleep 1.5
      return 0
    fi
    adb shell input swipe 540 1800 540 1200 800
    sleep 1
  done
  echo "WARNUNG: '$1' auch nach Scrollen nicht gefunden"
}

starten() {
  for i in 1 2 3 4 5 6; do
    if adb shell am start -W -n "$PKG/.MainActivity" | grep -q "Status: ok"; then break; fi
    echo "Start fehlgeschlagen, neuer Versuch in 5 s"
    sleep 5
  done
  sleep 4
  echo "Prozess: $(adb shell pidof $PKG || echo 'läuft NICHT')"
}
beenden() { adb shell am force-stop "$PKG"; }

# Gesamte Ausgabe mitschreiben
exec > >(tee -a "$OUT/ablauf.log") 2>&1

echo "Systemsprache: $(adb shell getprop persist.sys.locale) / $(adb shell getprop ro.product.locale)"
ls -la app/build/outputs/apk/debug/ || true

# Warten, bis Paketmanager und Launcher wirklich bereit sind
for i in $(seq 1 30); do
  adb shell pm path android > /dev/null 2>&1 && break
  sleep 5
done
adb shell input keyevent 82   # Bildschirm entsperren
# Animationen aus (mit Wiederholung, falls das System noch startet)
for i in 1 2 3 4 5 6; do
  adb shell settings put global window_animation_scale 0 \
    && adb shell settings put global transition_animation_scale 0 \
    && adb shell settings put global animator_duration_scale 0 \
    && break
  sleep 10
done
sleep 10

for i in 1 2 3 4 5; do
  if adb install -r -t app/build/outputs/apk/debug/app-debug.apk; then break; fi
  echo "Installation fehlgeschlagen, neuer Versuch in 10 s"
  sleep 10
done
adb shell pm path "$PKG" || echo "Paket ist NICHT installiert"

# 1) Erster Start ohne Daten
starten
shot 01-erststart
beenden

# 2) Beispieldaten einspielen
python3 .github/scripts/beispieldaten.py > /tmp/daten.json
adb push /tmp/daten.json /data/local/tmp/daten.json > /dev/null
adb shell "run-as $PKG sh -c 'mkdir -p files && cat > files/arbeitszeit.json' < /data/local/tmp/daten.json"
echo "Datei in der App: $(adb shell run-as $PKG ls -l files/ 2>&1)"

starten
shot 02-november

# 3) Oktober (wie in der alten App)
tippe "Vorheriger Monat"
shot 03-oktober-anfang
for i in 1 2 3 4; do adb shell input swipe 540 2000 540 600 1500; sleep 1; done
shot 04-oktober-ende

# 4) Tag bearbeiten
suche_und_tippe "Freitag, 23. Oktober 2026"
shot 05-tag-dialog
tippe "Beginn"
shot 06-uhrzeit
tippe "Abbrechen"
tippe "Abbrechen"

# 5) Berechnung
tippe "Weitere Optionen"
shot 07-menue
tippe "Berechnung"
shot 08-berechnung
adb shell input swipe 540 1700 540 700 400
shot 09-berechnung-unten
tippe "Schließen"

# 6) Monatsreport (PDF) erzeugen und teilen
tippe "Monatsreport teilen"
sleep 2
shot 10-teilen
adb shell input keyevent KEYCODE_BACK
adb exec-out run-as $PKG cat cache/berichte/Arbeitszeitnachweis_2026-10.pdf > "$OUT/Arbeitszeitnachweis_2026-10.pdf"

# 7) Bezahlte Überstunden
tippe "Bezahlte Überstunden"
shot 11-ueberstunden
tippe "Abbrechen"

# CSV-Export über das Menü
tippe "Weitere Optionen"
tippe "Monatsreport als CSV teilen"
sleep 2
adb shell input keyevent KEYCODE_BACK
adb exec-out run-as $PKG cat cache/berichte/Arbeitszeitnachweis_2026-10.csv > "$OUT/Arbeitszeitnachweis_2026-10.csv"

# Monat vor Beginn der Aufzeichnung
tippe "Vorheriger Monat"
shot 11b-vor-beginn
tippe "Nächster Monat"

# 8) Einstellungen
tippe "Einstellungen"
shot 12-einstellungen
adb shell input swipe 540 1900 540 500 400
shot 13-einstellungen-unten
tippe "Beginn der Aufzeichnung"
shot 14-datum
tippe "Abbrechen"
adb shell input keyevent KEYCODE_BACK
sleep 1

# 9) Stunden:Minuten-Format und umgekehrte Sortierung
tippe "Einstellungen"
tippe "Dezimalformat der Stundenanzeige"
tippe "Umgekehrte Sortierung der Tagesliste"
adb shell input keyevent KEYCODE_BACK
shot 15-format-sortierung

# 10) Gespeicherte Daten nach Neustart
beenden
starten
shot 16-nach-neustart
adb exec-out run-as $PKG cat files/arbeitszeit.json > "$OUT/arbeitszeit-gespeichert.json"

adb logcat -d -b crash > "$OUT/logcat-absturz.txt" 2>&1
adb logcat -d '*:E' | tail -300 > "$OUT/logcat-fehler.txt" 2>&1
echo "Fertig"
