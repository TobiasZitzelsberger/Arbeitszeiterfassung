"""Erzeugt Beispieldaten für die Emulator-Screenshots (keine echten Personendaten).

Oktober 2026 ist so gewählt, dass der Kopfbereich die Werte aus der alten App zeigt:
Soll 84,57 h, Ist 113,75 h, S. Vormonat 51,90 h, Saldo 81,08 h.
"""
import datetime as dt
import json

eintraege = []


def arbeit(tag, von, bis, pause=0, notiz=""):
    e = {"datum": tag.isoformat(), "typ": "ARBEIT", "beginn": von, "ende": bis}
    if pause:
        e["pauseMinuten"] = pause
    if notiz:
        e["notiz"] = notiz
    eintraege.append(e)


def abwesend(tag, typ):
    eintraege.append({"datum": tag.isoformat(), "typ": typ})


# Oktober 2026: Di-Fr 08:30-13:00, Sa 07:00-14:30 (30 min Pause), 3.10. Feiertag
for d in range(1, 32):
    tag = dt.date(2026, 10, d)
    wt = tag.weekday()  # 0 = Montag
    if d == 3:
        abwesend(tag, "FEIERTAG")
    elif d == 26:
        arbeit(tag, "08:30", "13:15")
    elif wt in (1, 2, 3, 4):
        arbeit(tag, "08:30", "13:00")
    elif wt == 5:
        arbeit(tag, "07:00", "14:30", 30)

# November 2026 bis heute: gemischte Einträge
heute = dt.date.today()
for d in range(2, 31):
    tag = dt.date(2026, 11, d)
    if tag > heute:
        break
    wt = tag.weekday()
    if d in (10, 11, 12):
        abwesend(tag, "URLAUB")
    elif d == 18:
        abwesend(tag, "KRANK")
    elif wt in (1, 3, 4):
        arbeit(tag, "08:30", "13:00", notiz="Inventur" if d == 20 else "")
    elif wt == 5:
        arbeit(tag, "07:00", "14:30", 30)
    elif wt == 2 and d == 25:
        arbeit(tag, "08:00", "11:00")

daten = {
    "format": "arbeitszeiterfassung",
    "version": 1,
    "eingerichtet": True,
    "arbeitgeber": {
        "name": "Metzgerei Muster",
        "wochenarbeitszeit": 20.0,
        "tageProWoche": 5,
        "beginnDerAufzeichnung": "2026-10-01",
        "startSaldo": 51.90,
    },
    "anzeige": {
        "vollerName": "Erika Mustermann",
        "programmansicht": "AKTUELLER_MONAT",
        "erweiterterTagessaldo": True,
        "dezimalformat": True,
        "umgekehrteSortierung": False,
    },
    "bezahlteUeberstunden": {},
    "eintraege": eintraege,
}

ist_oktober = 0.0
for e in eintraege:
    if e["datum"].startswith("2026-10") and e["typ"] == "ARBEIT":
        h1, m1 = map(int, e["beginn"].split(":"))
        h2, m2 = map(int, e["ende"].split(":"))
        ist_oktober += ((h2 * 60 + m2) - (h1 * 60 + m1) - e.get("pauseMinuten", 0)) / 60
assert abs(ist_oktober - 113.75) < 1e-9, ist_oktober

print(json.dumps(daten, ensure_ascii=False, indent=2))
