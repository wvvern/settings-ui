package dev.settingsui.internal.menu;

import dev.settingsui.api.InstalledMod;
import dev.settingsui.harness.Gallery;
import dev.settingsui.harness.MenuGame;
import dev.settingsui.harness.MenuWalk;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WalkTest {
    @TempDir Path folder;
    private TestMenu menu;

    private void size(int width, int height, int scale) {
        if (width > 0) menu = new TestMenu(folder, width, height, scale, new Gallery("lamps", "Lamps"), new Gallery("other", "Other mod"));
    }

    @Test
    void allPagesFitAtAllSizes() {
        MenuGame game = (MenuGame) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {MenuGame.class}, (self, method, with) -> {
            switch (method.getName()) {
                case "view":
                    return menu.menu();
                case "home":
                    return menu.home() == null;
                case "open":
                    menu.hosts.get("lamps").open(null);
                    return null;
                case "size":
                    size((int) with[0], (int) with[1], (int) with[2]);
                    return null;
                default:
                    throw new AssertionError(method);
            }
        });
        MenuWalk walk = new MenuWalk(game, this::save, Gallery.paths());
        while (walk.step()) {
            menu.time += 50;
            menu.frame();
        }
        assertEquals(Collections.emptySet(), walk.problems());
    }

    private void save(String name) {
        try {
            menu.save(name);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void openedPartsFitToo() {
        Set<String> problems = new TreeSet<>();
        for (int[] size : new int[][] {{640, 480, 2}, {1280, 720, 3}, {1920, 1080, 4}, {3840, 2160, 8}}) {
            size(size[0], size[1], size[2]);
            check(menu.home().click("theme"), "state-theme-list-" + size[0], problems);
            check(menu.open("lamps", "blocks").click("Color/0"), "state-color-" + size[0], problems);
            check(menu.open("lamps", "blocks").click("Style/0/2").pressRight("Style/row"), "state-reset-" + size[0], problems);
            check(menu.open("lamps", "keys").click("Next profile/0"), "state-key-" + size[0], problems);
        }
        menu = new TestMenu(folder, 1280, 720, 3, new Gallery("lamps", "Lamps"));
        check(menu.home().click("theme"), "state-theme-list-one-mod-1280", problems);
        menu = new TestMenu(folder, 640, 480, 2, new Gallery("lamps", "Lamps"));
        check(menu.home().click("theme"), "state-theme-list-one-mod-640", problems);
        assertEquals(Collections.emptySet(), problems);
    }

    @Test
    void whatTheMouseAndTheKeyboardTouchFitsToo() {
        Set<String> problems = new TreeSet<>();
        size(1280, 720, 3);
        menu.open("lamps", "blocks");
        for (String part : new String[] {"place/items", "tab/1", "Style/0/3", "Color/0", "Opacity/0", "close", "back", "mods"}) {
            menu.move(part);
            save("hover-" + part.replace('/', '-'));
        }
        check(menu.open("lamps", "profiles").click("PvP/0"), "hover-menu", problems);
        menu.move("menu/1");
        save("hover-menu-entry");
        menu.keys("escape").open("lamps", "blocks").keys("tab", "tab", "tab", "tab", "tab", "tab");
        save("focus-choice");
        menu.keys("tab", "tab", "tab");
        save("focus-color");
        menu.open("lamps", "fonts").keys("tab");
        for (int i = 0; i < 40 && !"Noto Serif".equals(menu.menu().focus()); i++) menu.keys("tab");
        save("focus-ordered");
        check(menu.open("lamps", "main"), "state-muted", problems);
        menu.open("lamps", "sounds").move(145, menu.menu().middleOf("Sound 2/0")[1]);
        assertEquals("block.example.Sound 2", menu.menu().tip());
        menu.time += 600;
        menu.frame();
        save("hover-detail");
        size(640, 480, 2);
        menu.open("lamps", "fonts", "add").move("Fonts/3");
        menu.time += 600;
        menu.frame();
        save("hover-short-button");
        menu.click("Fonts/1");
        save("field-in-use");
        assertEquals(Collections.emptySet(), problems);
    }

    @Test
    void everyThemeFits() {
        Set<String> problems = new TreeSet<>();
        for (int theme = 0; theme < 6; theme++) {
            size(1280, 720, 3);
            check(menu.home().click("theme").click("menu/" + theme), "theme-" + theme + "-home", problems);
            check(menu.open("lamps", "blocks"), "theme-" + theme + "-blocks", problems);
            check(menu.click("Outline/0"), "theme-" + theme + "-color", problems);
            check(menu.open("lamps", "fonts"), "theme-" + theme + "-fonts", problems);
            check(menu.open("lamps", "blocks", "exceptions"), "theme-" + theme + "-exceptions", problems);
            check(menu.open("lamps", "keys"), "theme-" + theme + "-keys", problems);
        }
        assertEquals(Collections.emptySet(), problems);
    }

    @Test
    void manyModsScroll() {
        InstalledMod[] mods = new InstalledMod[17];
        for (int i = 0; i < mods.length; i++) mods[i] = new Gallery("mod" + i, i == 3 ? "A mod with a name that is long" : "Mod " + i);
        Set<String> problems = new TreeSet<>();
        menu = new TestMenu(folder, 640, 480, 2, mods);
        check(menu.home(), "state-many", problems);
        check(menu.wheel(99), "state-many-end", problems);
        assertEquals(Collections.emptySet(), problems);
    }

    private void check(TestMenu menu, String name, Set<String> problems) {
        menu.time += 200;
        menu.tick().move(-1, -1);
        save(name);
        for (String overlap : menu.menu().overlaps()) problems.add(name + ": " + overlap);
        for (String cut : menu.menu().cuts()) problems.add(name + ": cut: " + cut);
    }
}
