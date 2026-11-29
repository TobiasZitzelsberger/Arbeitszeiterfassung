"""Sucht in einem uiautomator-Dump ein Element per Text/Beschreibung und gibt dessen Mittelpunkt aus."""
import re
import sys
import xml.etree.ElementTree as ET

datei, suche = sys.argv[1], sys.argv[2]
knoten = ET.parse(datei).getroot().iter("node")

treffer = []
for k in knoten:
    text = k.get("text", "")
    beschreibung = k.get("content-desc", "")
    if suche == text or suche == beschreibung:
        guete = 0
    elif suche in text or suche in beschreibung:
        guete = 1
    else:
        continue
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", k.get("bounds")))
    treffer.append((guete, (x2 - x1) * (y2 - y1), (x1 + x2) // 2, (y1 + y2) // 2))

if not treffer:
    sys.exit(f"nicht gefunden: {suche}")
treffer.sort()
_, _, x, y = treffer[0]
print(x, y)
