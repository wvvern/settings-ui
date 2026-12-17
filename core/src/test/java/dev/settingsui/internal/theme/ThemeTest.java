package dev.settingsui.internal.theme;

import dev.settingsui.testing.PixelSurface;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeTest {
    private static double light(int rgb) {
        double light = 0;
        double[] parts = {0.0722, 0.7152, 0.2126};
        for (int i = 0; i < parts.length; i++) {
            double part = (rgb >> 8 * i & 255) / 255.0;
            light += parts[i] * (part <= 0.03928 ? part / 12.92 : Math.pow((part + 0.055) / 1.055, 2.4));
        }
        return light + 0.05;
    }

    private static double contrast(int a, int b) { return Math.max(light(a) / light(b), light(b) / light(a)); }

    @Test
    void wordsCanBeReadOnTheGlassInFrontOfTheBrightestAndTheDarkestGame() {
        for (Theme theme : Theme.ALL) {
            for (int game : new int[] {PixelSurface.blend(-1, Theme.BEHIND), 0xFF000000}) {
                int window = PixelSurface.blend(game, theme.glass.window), side = PixelSurface.blend(window, theme.glass.side);
                int card = PixelSurface.blend(window, theme.glass.card), popup = PixelSurface.blend(game, theme.glass.popup);
                for (int ground : new int[] {window, side, card, popup}) {
                    String where = theme.name + " on " + Integer.toHexString(ground);
                    assertTrue(contrast(theme.ink, ground) >= 4.5, where);
                    assertTrue(contrast(theme.quiet, ground) >= 4.5, where);
                    assertTrue(contrast(theme.faint, ground) >= 3.4, where);
                }
            }
        }
    }
}
