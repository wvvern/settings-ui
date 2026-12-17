"""sync.py MOD REF            vendor a commit of this library into a mod
sync.py MOD --local          vendor the working tree for local testing (rejected by CI)
sync.py MOD --hashes         verify vendored files against settings-ui.lock without git
sync.py MOD --check          rebuild vendored files from the locked commit and verify
sync.py MOD --check --release   same as --check, also requiring a version tag"""

import argparse
import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

LIB = Path(__file__).resolve().parent.parent
LOCK = "settings-ui.lock"
SETTINGS = "modern/settings.gradle"
PROPERTIES = "modern/gradle.properties"
COPIED = re.compile(
    r"(core/src/(main|harness)|core/src/test(?=/java/dev/settingsui/testing/)|modern/common/src/main|legacy/(versions/[\d.]+/)?src/main)"
    r"/(java/dev|resources/assets|resources/dev)/settingsui/.+"
)
IN_A_MOD = re.compile(r"/(java|resources)/(dev/(\w+/)?|assets/(\w+_)?)settingsui/")
PACKAGE = re.compile(r"\bdev([./])settingsui\b")
KEY = re.compile(r'"settingsui\.')
FAMILY = "core/src/main/java/dev/settingsui/internal/meet/Family.java"
OWNER = "wvvern"
HEADER = "// From settings-ui (Apache License 2.0), renamed by its sync tool. Do not edit: the next sync replaces this file.\n"


class SyncError(Exception):
    pass


def git(*args):
    return subprocess.run(["git", "-C", str(LIB), *args], check=True, capture_output=True).stdout


def listed(*args):
    return [name for name in git(*args, "-z").decode().split("\0") if name]


def found(text, pattern, where):
    match = re.search(pattern, text, re.M)
    if not match:
        raise SyncError(f"{where}: missing pattern {pattern}")
    return match.group(1)


def sources(commit):
    if commit is None:
        names = listed("ls-files", "--cached", "--others", "--exclude-standard")
        names, read = [n for n in names if (LIB / n).is_file()], lambda n: (LIB / n).read_bytes()
    else:
        names, read = listed("ls-tree", "-r", "--name-only", commit), lambda n: git("show", f"{commit}:{n}")
    return {n: read(n) for n in names if COPIED.fullmatch(n) or n == SETTINGS}


def copy_for(mod, commit):
    """Return {dest_path: bytes} for the vendored copy in mod."""
    files = sources(commit)
    active = r"vcsVersion = '([^']+)'"
    ours = found(files[SETTINGS].decode(), active, SETTINGS)
    theirs = found((mod / SETTINGS).read_text(), active, f"{mod}/{SETTINGS}")
    if ours != theirs:
        raise SyncError(f"Stonecutter active version mismatch: library has {ours}, mod has {theirs}")
    properties = (mod / PROPERTIES).read_text()
    mod_id = found(properties, r"^mod_id\s*=\s*(\S+)", PROPERTIES)
    if not re.fullmatch(r"[a-z][a-z0-9_]*", mod_id):
        raise SyncError(f"mod_id must be a valid lowercase Java package segment: {mod_id}")
    author = found(properties, r"^mod_author *= *(\S.*?)\s*$", PROPERTIES)
    if not re.fullmatch(r"\w+", author):
        raise SyncError(f"mod_author must be a single word: {author}")

    def path(name):
        return PACKAGE.sub(rf"dev\1{mod_id}\1settingsui", name).replace("/assets/settingsui/", f"/assets/{mod_id}_settingsui/")

    def content(name, data):
        if not name.endswith((".java", ".json")):
            return data
        text = data.decode()
        if name == FAMILY:
            text = text.replace(f'"{OWNER}"', f'"{author}"')
        text = KEY.sub(f'"{mod_id}.ui.', path(text))
        return ((HEADER if name.endswith(".java") else "") + text).encode()

    return {path(n): content(n, d) for n, d in sorted(files.items()) if COPIED.fullmatch(n)}


def copied_now(mod):
    folders = [mod / "core/src", *(mod / "modern").glob("*/src"), mod / "legacy/src", *(mod / "legacy/versions").glob("*/src")]
    paths = [p for folder in folders for p in folder.rglob("*") if p.is_file()]
    return {name: p for p in paths if IN_A_MOD.search(name := p.relative_to(mod).as_posix())}


def lock_text(version, commit, files):
    hashes = {name: hashlib.sha256(data).hexdigest() for name, data in sorted(files.items())}
    return json.dumps({"version": version, "commit": commit, "files": hashes}, indent=2) + "\n"


def differences(wanted, now):
    for name in sorted(wanted.keys() | now.keys()):
        if name not in now:
            yield f"{name}: missing"
        elif name not in wanted:
            yield f"{name}: not from the library"
        elif now[name] != wanted[name]:
            yield f"{name}: changed"


def hashes(mod):
    files = json.loads((mod / LOCK).read_text())["files"]
    return list(differences(files, {n: hashlib.sha256(p.read_bytes()).hexdigest() for n, p in copied_now(mod).items()}))


def master():
    known = subprocess.run(["git", "-C", str(LIB), "rev-parse", "--verify", "-q", "origin/master"], capture_output=True)
    return "origin/master" if known.returncode == 0 else "master"


def check(mod, release):
    lock = json.loads((mod / LOCK).read_text())
    commit = lock["commit"]
    if commit is None:
        return ["vendored copy came from a local working tree, not a commit"]
    if not re.fullmatch(r"[0-9a-f]{40}", str(commit)):
        return [f"invalid commit SHA: {commit}"]
    if subprocess.run(["git", "-C", str(LIB), "merge-base", "--is-ancestor", commit, master()], capture_output=True).returncode:
        return [f"{commit} is not an ancestor of master"]
    if release and not git("tag", "--points-at", commit, "v[0-9]*").strip():
        return [f"{commit} has no version tag"]
    wanted = copy_for(mod, commit)
    wrong = list(differences(wanted, {n: p.read_bytes() for n, p in copied_now(mod).items()}))
    if (mod / LOCK).read_text() != lock_text(lock["version"], commit, wanted):
        wrong.append(f"{LOCK}: changed")
    return wrong


def sync(mod, ref):
    commit = git("rev-parse", "--verify", f"{ref}^{{commit}}").decode().strip() if ref else None
    files = copy_for(mod, commit)
    for path in copied_now(mod).values():
        path.unlink()
    for name, data in files.items():
        (mod / name).parent.mkdir(parents=True, exist_ok=True)
        (mod / name).write_bytes(data)
    version = git("describe", "--tags", "--always", commit).decode().strip() if commit else "local"
    (mod / LOCK).write_text(lock_text(version, commit, files))
    return len(files)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("mod", type=Path)
    parser.add_argument("ref", nargs="?")
    for option in ("--local", "--hashes", "--check", "--release"):
        parser.add_argument(option, action="store_true")
    args = parser.parse_args()
    if bool(args.ref) + args.local + args.hashes + args.check != 1:
        parser.error("specify exactly one of REF, --local, --hashes, or --check")
    try:
        if args.ref or args.local:
            print(f"{sync(args.mod, args.ref)} files")
            return
        wrong = hashes(args.mod) if args.hashes else check(args.mod, args.release)
    except (SyncError, OSError, subprocess.CalledProcessError) as error:
        sys.exit((getattr(error, "stderr", b"") or b"").decode().strip() or str(error))
    sys.exit("\n".join(wrong) or print("clean"))


if __name__ == "__main__":
    main()
