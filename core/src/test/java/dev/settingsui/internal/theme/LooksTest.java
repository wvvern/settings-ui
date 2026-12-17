package dev.settingsui.internal.theme;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LooksTest {
    private static final Theme USUAL = Theme.of("Tokyo Night"), NORD = Theme.of("Nord"), ROSE = Theme.of("Ros\u00e9 Pine");
    private final List<String> warnings = new ArrayList<>();
    @TempDir Path folder;

    private Path file() { return folder.resolve("settings-ui/family.json"); }

    private void write(String text) throws IOException {
        Files.createDirectories(file().getParent());
        Files.write(file(), text.getBytes(StandardCharsets.UTF_8));
    }

    private String text() throws IOException { return new String(Files.readAllBytes(file()), StandardCharsets.UTF_8); }

    private Looks looks() { return new Looks(file(), warnings::add); }

    private static void pick(Looks looks, Theme theme) {
        looks.show(theme);
        looks.keep();
    }

    @Test
    void theThemeIsWrittenAndReadAgain() throws IOException {
        Looks looks = looks();
        assertEquals(USUAL, looks.now());
        for (Theme theme : Theme.ALL) {
            pick(looks, theme);
            assertEquals(theme, looks().now());
        }
        assertEquals("{\n  \"theme\": \"Ros\u00e9 Pine\"\n}\n", text());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void whatThisVersionDoesNotKnowStays() throws IOException {
        write("{\"scale\": 2, \"theme\": \"Brown\", \"opacity\": 90}");
        Looks looks = looks();
        assertEquals(USUAL, looks.now());
        pick(looks, NORD);
        assertEquals("{\n  \"scale\": 2,\n  \"theme\": \"Nord\",\n  \"opacity\": 90\n}\n", text());
    }

    @Test
    void aChangeOfAnotherCopyIsSeen() {
        Looks one = looks(), two = looks();
        pick(one, NORD);
        two.reload();
        assertEquals(NORD, two.now());
    }

    @Test
    void aBrokenFileIsKeptBesideTheNewOneAndChangesNothingInTheGame() throws IOException {
        Looks looks = looks();
        pick(looks, NORD);
        write("{\"theme\": ");
        looks.reload();
        looks.reload();
        assertEquals(NORD, looks.now());
        assertEquals(1, warnings.size());
        pick(looks, ROSE);
        assertEquals("{\"theme\": ", new String(Files.readAllBytes(file().resolveSibling("family.json.broken")), StandardCharsets.UTF_8));
        assertEquals(ROSE, looks().now());
    }

    @Test
    void aThemeThatCannotBeSavedCountsUntilTheGameEnds() throws IOException {
        Files.write(folder.resolve("settings-ui"), new byte[0]);
        Looks looks = looks();
        pick(looks, NORD);
        looks.reload();
        assertEquals(NORD, looks.now());
        assertFalse(looks.keep());
        assertEquals(1, warnings.stream().filter(line -> line.startsWith("Cannot save")).count());
        Files.delete(folder.resolve("settings-ui"));
        assertTrue(looks.keep());
    }
}
