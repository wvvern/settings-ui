package dev.settingsui.internal.draw;

import dev.settingsui.api.Image;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PngTest {
    private static final String RGBA = "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACCAYAAACddGYaAAAAI0lEQVR4nGP4z8Dwn+E/QwMDw///DJycnAwnUoz+MzIx/wcAehUI"
        + "+b2mbFAAAAAASUVORK5CYII=";
    private static final String RGB = "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACCAIAAAASFvFNAAAAF0lEQVR4nGP4z8DAAMGcnJwnUowYmZgBNTUEfaannQUAAAAASUVO"
        + "RK5CYII=";
    private static final String GRAY = "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACCAAAAAC4HznGAAAAEElEQVR4nGNkMDJimHbiFwAGggK+LjRbnQAAAABJRU5ErkJggg==";
    private static final String GRAY_ALPHA = "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACCAQAAAA3fa6RAAAAF0lEQVR4nGNg+G/UkPKfYRrDif+//gMAKzgHa10dsVwAAAAASUVO"
        + "RK5CYII=";
    private static final String INDEXED = "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACAgMAAADgGo6JAAAACVBMVEX/AAAA/wAAAP8tSs2KAAAAAnRSTlP/AOW3MEoAAAAMSURB"
        + "VHicY5BgmAAAANwAqWznwCMAAAAASUVORK5CYII=";
    private static final String TWO_BITS = "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACAgMAAADgGo6JAAAACVBMVEX/AAAA/wAAAP8tSs2KAAAAAnRSTlP/AOW3MEoAAAAMSURB"
        + "VHicY5BgmAAAANwAqWznwCMAAAAASUVORK5CYII=";

    private static void assertPixels(String file, int... argb) {
        Image image = Png.read(Base64.getDecoder().decode(file));
        assertEquals(3, image.width);
        assertEquals(2, image.height);
        assertArrayEquals(argb, image.argb());
    }

    @Test
    void everyKindOfColorIsRead() {
        assertPixels(RGBA, 0xFFFF0000, 0x8000FF00, 0xFF0000FF, 0x00090909, 0xFFC86432, 0xFF010203);
        assertPixels(RGB, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF090909, 0xFFC86432, 0xFF010203);
        assertPixels(GRAY, 0xFF000000, 0xFF323232, 0xFF646464, 0xFF969696, 0xFFC8C8C8, 0xFFFAFAFA);
        assertPixels(GRAY_ALPHA, 0xFF000000, 0x80323232, 0xFF646464, 0x00969696, 0xFFC8C8C8, 0xFFFAFAFA);
        for (String file : new String[] {INDEXED, TWO_BITS}) {
            assertPixels(file, 0xFFFF0000, 0x0000FF00, 0xFF0000FF, 0xFF0000FF, 0x0000FF00, 0xFFFF0000);
        }
    }

    @Test
    void aBrokenFileIsOneKindOfProblem() {
        byte[] whole = Base64.getDecoder().decode(RGBA);
        for (int length = 0; length < whole.length - 12; length++) {
            byte[] part = Arrays.copyOf(whole, length);
            assertThrows(IllegalArgumentException.class, () -> Png.read(part), "the first " + length + " bytes");
        }
    }
}
