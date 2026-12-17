import json
import shutil
import stat
import subprocess
import tempfile
import unittest
from pathlib import Path

from tools import sync

CORE = "core/src/main/java/dev/settingsui/"
SETTINGS = "vcsVersion = '26.3'\n"


def _remove_readonly(func, path, _exc):
    Path(path).chmod(stat.S_IWRITE)
    func(path)


class SyncTest(unittest.TestCase):
    def setUp(self):
        folder = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, folder, onexc=_remove_readonly)
        self.lib, self.mod = folder / "lib", folder / "mod"
        before = sync.LIB
        self.addCleanup(setattr, sync, "LIB", before)
        sync.LIB = self.lib
        self.write(self.lib, "modern/settings.gradle", SETTINGS)
        self.write(self.lib, CORE + "api/Row.java", 'package dev.settingsui.api;\n"settingsui.on" "/assets/settingsui/lang"\n')
        self.write(self.lib, CORE + "internal/meet/Family.java", 'NAME = "wvvern"; FIRST = "wvv" + "ern"\n')
        self.write(self.lib, "core/src/main/resources/assets/settingsui/lang/en_us.json", '{"settingsui.on": "On"}\n')
        self.write(self.lib, "core/src/main/resources/dev/settingsui/internal/port/letters.txt", "A dev.settingsui\n")
        self.write(self.lib, "core/src/test/java/dev/settingsui/testing/Check.java", "check\n")
        self.write(self.lib, "core/src/test/java/dev/settingsui/OwnTest.java", "own\n")
        self.write(self.lib, "legacy/versions/1.8.9/src/main/java/dev/settingsui/game/GameFont.java", "font\n")
        git = ["git", "-C", str(self.lib), "-c", "user.name=a", "-c", "user.email=a@b", "-c", "commit.gpgsign=false"]
        self.git = lambda *args: subprocess.run([*git, *args], check=True, capture_output=True)
        self.git("init", "-q", "-b", "master")
        self.commit()
        self.write(self.lib, CORE + "api/Page.java", "page\n")
        self.commit()
        self.write(self.mod, "modern/settings.gradle", SETTINGS)
        self.write(self.mod, "modern/gradle.properties", "mod_id=albedo\nmod_author=wvvern\n")
        self.write(self.mod, "core/src/main/java/dev/albedo/core/Albedo.java", "the mod itself\n")
        sync.sync(self.mod, "master")

    def commit(self):
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "x")

    @staticmethod
    def write(root, name, text):
        (root / name).parent.mkdir(parents=True, exist_ok=True)
        (root / name).write_text(text)

    def test_the_copy_has_the_names_of_the_mod(self):
        copied = self.mod / "core/src/main/java/dev/albedo/settingsui"
        text = (copied / "api/Row.java").read_text()
        self.assertEqual(sync.HEADER + 'package dev.albedo.settingsui.api;\n"albedo.ui.on" "/assets/albedo_settingsui/lang"\n', text)
        words = self.mod / "core/src/main/resources/assets/albedo_settingsui/lang/en_us.json"
        self.assertEqual('{"albedo.ui.on": "On"}\n', words.read_text())
        letters = self.mod / "core/src/main/resources/dev/albedo/settingsui/internal/port/letters.txt"
        self.assertEqual("A dev.settingsui\n", letters.read_text())
        self.assertTrue((self.mod / "core/src/test/java/dev/albedo/settingsui/testing/Check.java").exists())
        self.assertFalse((self.mod / "core/src/test/java/dev/albedo/settingsui/OwnTest.java").exists())
        self.assertEqual([], sync.check(self.mod, release=False))
        self.assertEqual([], sync.hashes(self.mod))

    def test_an_edit_a_new_file_and_a_missing_file_are_found(self):
        copied = self.mod / "core/src/main/java/dev/albedo/settingsui/api"
        (copied / "Row.java").write_text("edited\n")
        (copied / "More.java").write_text("more\n")
        (copied / "Page.java").unlink()
        prefix = "core/src/main/java/dev/albedo/settingsui/api/"
        expected = [prefix + "More.java: not from the library", prefix + "Page.java: missing", prefix + "Row.java: changed"]
        self.assertEqual(expected, sync.check(self.mod, release=False))
        self.assertEqual(expected, sync.hashes(self.mod))

    def test_an_edited_resource_is_found(self):
        (self.mod / "core/src/main/resources/dev/albedo/settingsui/internal/port/letters.txt").write_text("B\n")
        self.assertEqual(1, len(sync.hashes(self.mod)))

    def test_file_and_lock_edited_together_are_found_with_the_commit(self):
        name = "core/src/main/java/dev/albedo/settingsui/api/Page.java"
        (self.mod / name).write_bytes(b"edited\n")
        lock = json.loads((self.mod / sync.LOCK).read_text())
        lock["files"][name] = sync.hashlib.sha256(b"edited\n").hexdigest()
        (self.mod / sync.LOCK).write_text(json.dumps(lock, indent=2) + "\n")
        self.assertEqual([], sync.hashes(self.mod))
        self.assertEqual([name + ": changed", "settings-ui.lock: changed"], sync.check(self.mod, release=False))

    def test_a_commit_outside_of_master_is_refused(self):
        self.git("checkout", "-q", "-b", "side")
        self.write(self.lib, CORE + "api/Side.java", "side\n")
        self.commit()
        sync.sync(self.mod, "side")
        self.assertIn("is not an ancestor of master", sync.check(self.mod, release=False)[0])

    def test_a_release_needs_a_tag(self):
        self.assertIn("has no version tag", sync.check(self.mod, release=True)[0])
        self.git("tag", "v0.1.0")
        self.assertEqual([], sync.check(self.mod, release=True))

    def test_a_copy_of_the_working_folder_is_refused_but_its_hashes_are_right(self):
        self.write(self.lib, CORE + "api/New.java", "new\n")
        sync.sync(self.mod, None)
        self.assertTrue((self.mod / "core/src/main/java/dev/albedo/settingsui/api/New.java").exists())
        self.assertEqual([], sync.hashes(self.mod))
        self.assertEqual(["vendored copy came from a local working tree, not a commit"], sync.check(self.mod, release=False))

    def test_a_file_that_the_library_dropped_goes(self):
        sync.sync(self.mod, "master~1")
        self.assertFalse((self.mod / "core/src/main/java/dev/albedo/settingsui/api/Page.java").exists())
        self.assertTrue((self.mod / "core/src/main/java/dev/albedo/core/Albedo.java").exists())

    def test_an_odd_lock_or_tag_is_refused(self):
        self.git("tag", "nightly")
        self.assertIn("has no version tag", sync.check(self.mod, release=True)[0])
        lock = json.loads((self.mod / sync.LOCK).read_text())
        (self.mod / sync.LOCK).write_text(json.dumps({**lock, "commit": "master"}))
        self.assertEqual(["invalid commit SHA: master"], sync.check(self.mod, release=False))

    def test_a_copy_without_the_names_of_the_mod_and_one_in_a_loader_are_found(self):
        self.write(self.mod, "core/src/main/java/dev/settingsui/api/Row.java", "x\n")
        self.write(self.mod, "modern/fabric/src/main/java/dev/albedo/settingsui/game/More.java", "x\n")
        self.assertEqual(2, len(sync.hashes(self.mod)))

    def test_an_author_of_two_words_is_refused(self):
        self.write(self.mod, "modern/gradle.properties", "mod_id=lamps\nmod_author=John Smith\n")
        with self.assertRaisesRegex(sync.SyncError, "single word"):
            sync.sync(self.mod, "master")

    def test_an_id_that_cannot_name_a_package_is_refused(self):
        self.write(self.mod, "modern/gradle.properties", "mod_id=volume-mixer\nmod_author=wvvern\n")
        with self.assertRaisesRegex(sync.SyncError, "Java package"):
            sync.sync(self.mod, "master")

    def test_another_active_version_is_refused(self):
        self.write(self.mod, "modern/settings.gradle", "vcsVersion = '26.2'\n")
        with self.assertRaisesRegex(sync.SyncError, "library has 26.3"):
            sync.sync(self.mod, "master")

    def test_the_mods_of_another_author_are_another_family(self):
        self.write(self.mod, "modern/gradle.properties", "mod_id=lamps\nmod_author=somebody\n")
        sync.sync(self.mod, "master")
        family = self.mod / "core/src/main/java/dev/lamps/settingsui/internal/meet/Family.java"
        self.assertIn('NAME = "somebody"; FIRST = "wvv" + "ern"', family.read_text())


if __name__ == "__main__":
    unittest.main()
