"""lint.py: validate repository hygiene, layer imports, version guards, and language keys."""

import json
import re
import subprocess
import sys
from pathlib import Path

LIB = Path(__file__).resolve().parent.parent
CORE = "core/src/main/java/dev/settingsui/"
TABLE = "tools/versions.md"
LAYERS = {
    "port": set(),
    "draw": {"port"},
    "theme": {"text"},
    "text": set(),
    "meet": {"text"},
    "page": {"text"},
    "menu": {"port", "draw", "theme", "text", "meet", "page"},
}
IMPORT = re.compile(r"^import (?:static )?dev\.settingsui\.internal\.(\w+)\.", re.M)
CONDITION = re.compile(r"//\?.*(?:if|elif) (.*)")
VERSION = re.compile(r"\d+\.\d+(?:\.\d+)?")
HOLE = re.compile(r"%(?:\d+\$)?s")


def hygiene(name, data):
    if b"\0" in data[:8000]:
        return
    for number, line in enumerate(data.split(b"\n"), 1):
        if b"\t" in line and not name.endswith(".bat"):
            yield f"{name}:{number}: use spaces, not tabs"
        if line.rstrip(b" \t") != line:
            yield f"{name}:{number}: trailing whitespace"
        if not line.isascii() and "/lang/" not in name:
            yield f"{name}:{number}: non-ASCII character"
    if data and not data.endswith(b"\n"):
        yield f"{name}: missing trailing newline"


def layers(name, text):
    if not name.startswith(CORE + "internal/"):
        return
    layer = name.removeprefix(CORE + "internal/").split("/")[0]
    for other in sorted(set(IMPORT.findall(text)) - LAYERS[layer] - {layer}):
        yield f"{name}: layer {layer} must not import layer {other}"


def conditions(name, text, table):
    if name.startswith("modern/") and name.endswith(".java"):
        for version in sorted({v for c in CONDITION.findall(text) for v in VERSION.findall(c)}):
            if f"| `{version}` |" not in table:
                yield f"{name}: version {version} is missing from {TABLE}"


def words(files):
    languages = {n: json.loads(t) for n, t in files.items() if "/lang/" in n and n.startswith("core/src/main/")}
    english = next(w for n, w in languages.items() if n.endswith("en_us.json"))
    code = "".join(t for n, t in files.items() if n.endswith(".java") and "/src/main/" in n)
    used = set(re.findall(r'"(settingsui\.[\w.]+\w)"', code))
    used |= {key for key in english if key.startswith("settingsui.say.") and f'"{key.removeprefix("settingsui.say.")}"' in code}
    yield from (f"missing translation key: {key}" for key in sorted(used - english.keys()))
    yield from (f"unused translation key: {key}" for key in sorted(english.keys() - used))
    for name, texts in languages.items():
        for key, text in texts.items():
            if key not in english:
                yield f"{name}: {key} missing from en_us.json"
            elif sorted(HOLE.findall(text)) != sorted(HOLE.findall(english[key])):
                yield f"{name}: {key} placeholders do not match en_us.json"


def main():
    listed = subprocess.run(["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard"], cwd=LIB, check=True, capture_output=True).stdout
    data = {n: (LIB / n).read_bytes() for n in listed.decode().split("\0") if n and (LIB / n).is_file()}
    files = {n: d.decode("utf-8", "replace") for n, d in data.items()}
    wrong = [p for n, d in data.items() for p in hygiene(n, d)]
    for name, text in files.items():
        wrong += [*layers(name, text), *conditions(name, text, files[TABLE])]
    active = re.search(r"vcsVersion = '([^']+)'", files["modern/settings.gradle"]).group(1)
    if f"stonecutter.active '{active}'" not in files["modern/stonecutter.gradle"]:
        wrong.append(f"modern/stonecutter.gradle: active version must be {active}")
    version = [int(n) for n in re.search(r"^version=(\d+)\.(\d+)\.(\d+)$", files["modern/gradle.properties"], re.M).groups()]
    if f"VERSION = {version[0] * 10000 + version[1] * 100 + version[2]};" not in files[CORE + "internal/meet/Meeting.java"]:
        wrong.append("Meeting.java: VERSION does not match modern/gradle.properties")
    wrong += words(files)
    sys.exit("\n".join(wrong) or None)


if __name__ == "__main__":
    main()
