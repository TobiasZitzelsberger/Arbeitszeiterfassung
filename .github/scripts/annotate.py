"""Wandelt Fehler aus build.log in GitHub-Annotations um.

So sind Compiler- und Testfehler direkt am Commit sichtbar
(Checks-Ansicht in GitHub), ohne das komplette Log öffnen zu müssen.
"""
import os
import re
import sys

LOG = sys.argv[1] if len(sys.argv) > 1 else "build.log"
WORKSPACE = os.environ.get("GITHUB_WORKSPACE", os.getcwd()).rstrip("/") + "/"
MAX_ANNOTATIONS = 10  # GitHub zeigt pro Step maximal 10 Fehler-Annotations an


def esc(text: str) -> str:
    return text.replace("%", "%25").replace("\r", "").replace("\n", "%0A")


def emit(message: str, file: str = None, line: str = None, col: str = None):
    props = []
    if file:
        props.append(f"file={file}")
    if line:
        props.append(f"line={line}")
    if col:
        props.append(f"col={col}")
    prefix = "::error " + ",".join(props) if props else "::error"
    print(f"{prefix}::{esc(message[:4000])}")


try:
    with open(LOG, encoding="utf-8", errors="replace") as f:
        lines = f.read().splitlines()
except FileNotFoundError:
    emit("build.log fehlt")
    sys.exit(0)

count = 0
seen = set()

# 1) Kotlin-Compilerfehler: "e: file:///pfad/Datei.kt:12:5 Meldung"
kotlin_err = re.compile(r"^e: (?:file://)?(.+?\.kts?):(\d+):(\d+) (.*)$")
for raw in lines:
    m = kotlin_err.match(raw.strip())
    if not m or count >= MAX_ANNOTATIONS:
        continue
    path, line, col, msg = m.groups()
    path = path.replace(WORKSPACE, "")
    key = (path, line, msg)
    if key in seen:
        continue
    seen.add(key)
    emit(msg, path, line, col)
    count += 1

# 2) Fehlgeschlagene Tests: "Klasse > testname FAILED" + folgende Zeilen
for i, raw in enumerate(lines):
    if count >= MAX_ANNOTATIONS:
        break
    if raw.rstrip().endswith(" FAILED") and ">" in raw:
        detail = "\n".join(l.strip() for l in lines[i + 1:i + 4] if l.strip())
        emit(f"Test fehlgeschlagen: {raw.strip()}\n{detail}")
        count += 1

# 3) Allgemeine Gradle-Fehler: Block nach "* What went wrong:"
for i, raw in enumerate(lines):
    if count >= MAX_ANNOTATIONS:
        break
    if raw.strip() == "* What went wrong:":
        block = []
        for l in lines[i + 1:i + 40]:
            if l.startswith("* Try:") or l.startswith("* Exception is:"):
                break
            block.append(l)
        emit("Gradle: " + "\n".join(block).strip())
        count += 1

# 4) Android-Ressourcen-/Lint-Fehler: "ERROR: ...", "error: ..."
for raw in lines:
    if count >= MAX_ANNOTATIONS:
        break
    s = raw.strip()
    if (s.startswith("ERROR:") or s.startswith("error:") or "AAPT: error" in s) and s not in seen:
        seen.add(s)
        emit(s)
        count += 1

if count == 0:
    tail = "\n".join(lines[-60:])
    emit("Build fehlgeschlagen, keine bekannten Fehlermuster. Letzte Zeilen:\n" + tail)
