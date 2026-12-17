package dev.settingsui.internal.text;

import dev.settingsui.api.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WordsTest {
    private final List<String> warnings = new ArrayList<>();

    private void game(String key, String text) {
        Words.install("none", asked -> asked.equals(key) ? text : asked, warnings::add);
    }

    @AfterEach
    void backToEnglish() {
        Words.install("none", key -> null, text -> { });
    }

    @Test
    void theGameWinsOverEnglishAndEnglishOverTheKey() {
        game("settingsui.more", "Mehr");
        assertEquals("Mehr", Text.of("settingsui.more").get());
        assertEquals("On", Text.of("settingsui.on").get());
        assertEquals("settingsui.nowhere", Text.of("settingsui.nowhere").get());
        assertEquals("settingsui.nowhere", Text.of("settingsui.nowhere").get());
        assertEquals(Collections.singletonList("No words for settingsui.nowhere"), warnings);
    }

    @Test
    void argumentsFillTheHoles() {
        assertEquals("b a 5%", Words.fill("%2$s %s 5%%", "a", "b"));
        assertNull(Words.fill("%s %s", "a"));
        assertNull(Words.fill("nothing", "a"));
    }

    @Test
    void aTranslationWithWrongArgumentsGivesWayToEnglish() {
        game("settingsui.percent", "%s von %s");
        assertEquals("20%", Text.percent(20).get());
        assertEquals("+0.25", Text.signed(0.25).get());
        assertEquals("-4", Text.signed(-4).get());
    }
}
