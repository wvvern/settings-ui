package dev.settingsui.internal.menu;

import dev.settingsui.harness.Gallery;
import dev.settingsui.internal.draw.Weight;
import dev.settingsui.internal.draw.Writer;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorPickerTest {
    private final Gallery lamps = new Gallery("lamps", "Lamps");
    @TempDir Path folder;

    @Test
    void nothingMovesWhileAColorIsDragged() {
        for (int[] size : new int[][] {{1280, 720, 2}, {1920, 1080, 4}, {640, 480, 1}}) {
            TestMenu menu = new TestMenu(folder, size[0], size[1], size[2], lamps);
            float[][] places = places(menu.open("lamps", "blocks").click("Outline/0"));
            float[] square = menu.menu().middleOf("color/square");
            menu.press("color/square");
            for (int i = -60; i <= 60; i += 7) {
                assertArrayEquals(places, places(menu.drag(square[0] + i, square[1] - i / 2f)));
            }
            menu.release().click("color/5").click("color/hex").keys("ctrl a").type("1");
            assertArrayEquals(places, places(menu));
        }
    }

    @Test
    void aPastedCodeTakesThePlaceOfTheOldOne() {
        TestMenu menu = new TestMenu(folder, 1280, 720, 2, lamps);
        menu.clipboard = "#123456";
        menu.open("lamps", "blocks").click("Outline/0").click("color/hex").keys("ctrl v");
        assertEquals("#123456", menu.menu().state.edit.text);
    }

    private float[][] places(TestMenu menu) {
        return Arrays.stream(new String[] {"over", "color/hex", "color/hue", "Outline/0", "Outline/row"}).map(id -> {
            Hit hit = menu.menu().state.hit(id);
            return new float[] {hit.x, hit.y, hit.w, hit.h};
        }).toArray(float[][]::new);
    }

    @Test
    void allColorCodesAreEquallyWideAndFitIntoTheButton() {
        Writer writer = new TestMenu(folder, 1280, 720, 2, lamps).open("lamps").hosts.get("lamps").painter.writer;
        float wide = writer.width(Writer.code("#000000"), Weight.TEXT);
        for (String code : new String[] {"#111111", "#DDDDDD", "#1A9F0C", "#abcdef"}) {
            assertEquals(wide, writer.width(Writer.code(code), Weight.TEXT), 0.01f, code);
        }
        assertTrue(wide <= 66.5f, wide + "");
        assertEquals("\u0663", Writer.code("\u0663"), "a digit of another script");
    }
}
