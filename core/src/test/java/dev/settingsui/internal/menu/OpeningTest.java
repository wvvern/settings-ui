package dev.settingsui.internal.menu;

import dev.settingsui.harness.Gallery;
import dev.settingsui.internal.port.Surface;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpeningTest {
    private final Gallery lamps = new Gallery("lamps", "Lamps");
    @TempDir Path folder;
    private TestMenu menu;

    @BeforeEach
    void open() {
        menu = new TestMenu(folder, 1280, 720, 2, lamps, new Gallery("other", "Other mod"));
        for (int i = 0; i < menu.world.length; i++) menu.world[i] = 0xFF000000 | i * 0x010305 & 0xFFFFFF;
    }

    private int distance(int[] shown, float part) {
        int most = 0;
        for (int y = 0; y < 720; y += 3) {
            for (int x = 0; x < 1280; x += 3) {
                for (int shift = 0; shift < 24; shift += 8) {
                    int game = menu.world[y * 1280 + x] >> shift & 255, last = shown[y * 1280 + x] >> shift & 255;
                    most = Math.max(most, Math.abs((menu.pixel(x, y) >> shift & 255) - Math.round(game + (last - game) * part)));
                }
            }
        }
        return most;
    }

    private int[] picture() {
        int[] all = new int[1280 * 720];
        for (int i = 0; i < all.length; i++) all[i] = menu.pixel(i % 1280, i / 1280);
        return all;
    }

    @Test
    void allPartsFadeInTogetherInATenthOfASecond() {
        menu.open("lamps", "blocks").time += 100;
        int[] shown = menu.frame().pixel(0, 0) == 0 ? null : picture();
        menu.close();
        menu.open("lamps", "blocks");
        assertEquals(0, distance(shown, 0), 1, "nothing at first");
        menu.time += 50;
        menu.frame();
        assertEquals(0, distance(shown, 0.75f), 12, "most of it after half of the time");
        menu.time += 50;
        menu.frame();
        assertEquals(0, distance(shown, 1));
        int builds = menu.menu().builds();
        menu.time += 50;
        menu.frame();
        assertEquals(builds, menu.menu().builds(), "a still menu costs nothing again");
        assertFalse(menu.textures().contains(Surface.SHARP));
    }

    @Test
    void theFirstFrameTakesInput() {
        menu.open("lamps", "blocks").click("Style/0/2");
        assertEquals("Tint", lamps.value("blocks style", "Flat").get());
    }

    @Test
    void onlyTheFirstMenuFadesIn() {
        menu.home().time += 100;
        menu.frame().click("lamps/1");
        assertFalse(menu.textures().contains(Surface.SHARP));
        menu.close();
        assertTrue(menu.open("lamps").textures().contains(Surface.SHARP));
        menu.close();
        assertTrue(menu.textures().isEmpty());
    }

    @Test
    void theMenuOpensAtOnceWhereTheGameCannotBeBlurred() {
        menu.stopBlur();
        menu.open("lamps", "blocks");
        assertTrue(menu.textures().stream().noneMatch(name -> name.equals(Surface.SHARP) || name.equals(Surface.GAME)));
    }
}
