package dev.settingsui.internal.draw;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LettersTest {
    @Test
    void everyBakedGlyphDrawsSlantedWithoutOverflowAndLeansRight() {
        for (int font = 0; font < 3; font++) {
            Letters letters = Letters.of(font);
            for (int code = 0; code < 0x10000; code++) {
                Letters.Letter glyph = letters.get(code);
                if (glyph == null || glyph.isEmpty()) continue;
                for (float shift : new float[] {0f, 0.25f, 0.5f, 0.75f}) {
                    Letters.Picture pic = Letters.draw(glyph, 28f, shift, true);
                    assertTrue(pic.width > 0 && pic.height > 0, "empty bounds for code " + code);
                }
            }
        }
        Letters regular = Letters.of(0);
        Letters.Picture upright = Letters.draw(regular.get('I'), 28f, 0f, false);
        Letters.Picture slanted = Letters.draw(regular.get('I'), 28f, 0f, true);
        assertTrue(topCentroidX(slanted) > topCentroidX(upright) + 1.0, "top of italic I should lean right");
    }

    private static double topCentroidX(Letters.Picture pic) {
        double sumX = 0, sumW = 0;
        int rows = Math.max(1, pic.height / 4);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < pic.width; col++) {
                int alpha = pic.mask[row * pic.width + col] >>> 24;
                sumX += (pic.x + col) * (double) alpha;
                sumW += alpha;
            }
        }
        return sumX / sumW;
    }
}
