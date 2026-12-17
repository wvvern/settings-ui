package dev.settingsui.internal.menu;

import dev.settingsui.harness.Gallery;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PixelTest {
    private static final int[][] SIZES = {{1280, 720, 2}, {1920, 1080, 3}, {2560, 1440, 3}, {3840, 2160, 5}};
    @TempDir Path folder;
    private final Set<String> wrong = new TreeSet<>();
    private TestMenu menu;
    private int pixel;

    private void open(int[] size) {
        menu = new TestMenu(folder, size[0], size[1], 3, new Gallery("lamps", "Lamps"), new Gallery("other", "Other mod"));
        pixel = size[2];
    }

    @Test
    void everyThinPartIsAWholeNumberOfPixels() {
        for (int[] size : SIZES) {
            open(size);
            check("home", menu.home());
            check("themes", menu.click("theme"));
            for (List<String> path : Gallery.paths()) check(String.join("/", path), menu.open("lamps", path.toArray(new String[0])));
            check("color", menu.open("lamps", "blocks").click("Outline/0"));
            check("reset", menu.keys("escape").click("Style/0/2").pressRight("Style/row"));
            check("focus", menu.keys("escape", "tab", "tab"));
            check("more", menu.open("lamps", "profiles").click("PvP/0"));
            check("form", menu.click("menu/0"));
        }
        assertEquals(Collections.emptySet(), wrong);
    }

    @Test
    void theLineOfABoxLooksTheSameInItsWholeWidth() {
        for (int[] size : SIZES) {
            open(size);
            for (String page : new String[] {"blocks", "main", "fonts", "sky", "teams", "keys", "items", "profiles"}) {
                menu.open("lamps", page).move(0, 0).time += 200;
                if (page.equals("main")) menu.click("Music/inside").move(0, 0);
                Sizes s = new Sizes(menu.width(), menu.height(), 0);
                menu.frame();
                even(page + " window", s.x, s.y + 12, s.w, s.h - 24, s.scale);
                for (Hit hit : menu.menu().state.hits) {
                    if (hit.id.endsWith("/row") && hit.h > Sizes.FIELD && hit.isSeen() && hit.y + hit.h < s.pageY() + s.pageH() - 4) {
                        even(page + " " + hit.id, hit.x - 1, hit.y + 5, hit.w + 2, hit.h - 10, s.scale);
                    }
                }
            }
        }
        assertEquals(Collections.emptySet(), wrong);
    }

    private void even(String name, float x, float y, float w, float h, float scale) {
        int left = Math.round(x * scale), right = Math.round((x + w) * scale) - pixel;
        for (int from : new int[] {left, right}) {
            for (int row = Math.round(y * scale); row < Math.round((y + h) * scale); row++) {
                for (int i = 1; i < pixel; i++) {
                    if (menu.pixel(from + i, row) != menu.pixel(from, row)) wrong.add(menu.width() + " " + name + " at " + from);
                }
            }
        }
    }

    private void check(String name, TestMenu shown) {
        menu.time += 200;
        Sizes s = new Sizes(shown.width(), shown.height(), 0);
        int end = Math.round((s.pageY() + s.pageH()) * s.scale);
        for (int[] fill : menu.frame().fills()) {
            int thin = Math.min(fill[2] - fill[0], fill[3] - fill[1]);
            if (fill[3] != end && (thin < pixel || thin < 3 * pixel && thin % pixel != 0)) wrong.add(menu.width() + " " + name + " " + thin + " at "
                + Arrays.toString(fill));
        }
    }
}
