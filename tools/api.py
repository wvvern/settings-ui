"""api.py: fail if a public API signature exposes an internal type.
api.py TAG: also diff public API signatures since TAG and report the required semver bump."""

import re
import subprocess
import sys
import tempfile
from pathlib import Path

LIB = Path(__file__).resolve().parent.parent
MAIN = "core/src/main/java"
INTERNAL = re.compile(r"dev\.settingsui\.(?!api\.)")
OURS = re.compile(r"\.(Row|Page|Place|Menu|Store|Canvas)(<.*>)?$")


def run(*command, **more):
    return subprocess.run(command, check=True, capture_output=True, cwd=LIB, **more).stdout


def signatures(ref):
    with tempfile.TemporaryDirectory() as folder:
        if ref:
            run("tar", "-x", "-C", folder, input=run("git", "archive", ref, MAIN))
        root = Path(folder) / MAIN if ref else LIB / MAIN
        run("javac", "--release", "8", "-Xlint:-options", "-d", f"{folder}/out", *map(str, root.rglob("*.java")))
        classes = sorted(map(str, (Path(folder) / "out").rglob("settingsui/api/*.class")))
        found, owner = set(), ""
        for line in run("javap", "-protected", *classes).decode().splitlines():
            if line.endswith("{"):
                owner = line[:-2]
                found.add(owner)
            elif line.startswith("  "):
                found.add(f"{owner} :: {line.strip()}")
        return found


def needed(old, new):
    types = {line for line in old if "::" not in line}
    added = new - old
    hard = [
        a
        for a in added
        if " abstract " in a.split("::")[-1] and (owner := a.split(" ::")[0]) in types and not OURS.search(owner.split(" extends ")[0])
    ]
    return "major" if old - new or hard else "minor" if added else "patch"


def main():
    new = signatures(None)
    leaks = sorted(line for line in new if INTERNAL.search(line))
    if len(sys.argv) > 1:
        old = signatures(sys.argv[1])
        for mark, lines in (("-", old - new), ("+", new - old)):
            for line in sorted(lines):
                print(mark, line)
        print("needs:", needed(old, new))
    sys.exit("\n".join("internal type in public API: " + line for line in leaks) or None)


if __name__ == "__main__":
    main()
