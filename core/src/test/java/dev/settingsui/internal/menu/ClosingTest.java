package dev.settingsui.internal.menu;

import dev.settingsui.harness.Gallery;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClosingTest {
    private final Gallery lamps = new Gallery("lamps", "Lamps");
    @TempDir Path folder;
    private TestMenu menu;

    @BeforeEach
    void open() {
        menu = new TestMenu(folder, 1280, 720, 2, lamps, new Gallery("other", "Other mod"));
    }

    private Object is(String setting, Object usual) { return lamps.value(setting, usual).get(); }

    private String firstField() { return menu.menu().state.hits.stream().filter(hit -> hit.isField).findFirst().get().id; }

    @Test
    void theKeyOfTheMenuAlsoClosesIt() {
        menu.open("lamps", "blocks").keys("f9");
        assertFalse(menu.isOpen());
    }

    @Test
    void theInventoryKeyClosesTheMenuFromEveryPage() {
        for (String[] path : new String[][] {{"blocks"}, {"blocks", "exceptions", "1"}, {"keys"}}) {
            menu.open("lamps", path).keys("e");
            assertFalse(menu.isOpen());
        }
        menu.home().keys("e");
        assertFalse(menu.isOpen());
        menu.inventoryKey = "key.keyboard.i";
        menu.open("lamps").keys("e");
        assertTrue(menu.isOpen());
        menu.keys("i");
        assertFalse(menu.isOpen());
        menu.inventoryKey = "key.mouse.4";
        menu.open("lamps").pressOther("key.mouse.5");
        assertTrue(menu.isOpen());
        menu.pressOther("key.mouse.4");
        assertFalse(menu.isOpen());
    }

    @Test
    void settingsThatCannotBeReadCloseTheMenu() {
        menu.open("lamps", "blocks").click("Style/0/2");
        lamps.failsToRead = true;
        menu.time += 1000;
        menu.frame();
        assertFalse(menu.isOpen());
        assertEquals(1, lamps.left);
    }

    @Test
    void theInventoryKeyIsALetterInAField() {
        menu.open("lamps", "servers").click(firstField()).type("e");
        assertEquals("e", is("server 1", ""));
        menu.open("lamps", "blocks").click("Color/0").click("color/hex").keys("ctrl a").type("#e53935");
        assertEquals(0xFFE53935, is("blocks color", 0));
        menu.inventoryKey = "key.mouse.4";
        menu.pressOther("key.mouse.4");
        assertTrue(menu.isOpen());
    }

    @Test
    void theInventoryKeyCanBeChosenForAControlOfAMod() {
        menu.open("lamps", "keys").click("Turn Lamps on and off/0");
        menu.down.add("key.keyboard.e");
        menu.keys("e");
        assertEquals("key.keyboard.e", is("key", ""));
        menu.keys("e");
        assertTrue(menu.isOpen(), "it is still held");
        menu.down.clear();
        menu.frame().keys("e");
        assertFalse(menu.isOpen());
    }

    @Test
    void aKeyThatWentDownDuringADragDoesNotCloseTheMenuAfterIt() {
        menu.open("lamps", "blocks").press("Color/0");
        menu.down.add("key.keyboard.e");
        menu.release().keys("e");
        assertTrue(menu.isOpen());
        menu.down.clear();
        menu.keys("e");
        assertTrue(menu.isOpen(), "the last repeat came late");
        menu.keys("e");
        assertFalse(menu.isOpen());
    }

    @Test
    void theInventoryKeyClosesAlsoWhenSomethingLiesOverThePage() {
        menu.open("lamps", "blocks").click("Color/0").keys("e");
        assertFalse(menu.isOpen());
        menu.home().click("theme").keys("e");
        assertFalse(menu.isOpen());
    }

    @Test
    void aKeyThatWasHeldWhenTheMenuOpenedDoesNotCloseIt() {
        for (String key : new String[] {"e", "f9"}) {
            menu.down.add("key.keyboard." + key);
            menu.open("lamps").keys(key, key);
            assertTrue(menu.isOpen());
            menu.down.clear();
            menu.frame().keys(key);
            assertFalse(menu.isOpen());
        }
    }

    @Test
    void theMenuIsGoneAtOnceButKeepsTheKeyFromTheGameUntilItIsUp() {
        menu.open("lamps", "blocks");
        menu.down.add("key.keyboard.e");
        menu.keys("e");
        assertEquals(1, lamps.left);
        assertEquals(menu.world[0], menu.pixel(640, 360));
        assertTrue(menu.keys("e", "e").isOpen());
        menu.down.clear();
        assertFalse(menu.frame().isOpen());
        assertEquals(1, lamps.left);
    }

    @Test
    void everyWayToCloseLeadsToTheScreenThatOpenedTheMenu() {
        for (String way : new String[] {"e", "f9", "close"}) {
            boolean[] isBack = {false};
            menu.hosts.get("lamps").open(() -> {
                menu.show(null);
                isBack[0] = true;
            });
            menu.frame().click("mods").click("other/1");
            if (way.equals("close")) menu.click("close");
            else menu.keys(way);
            assertTrue(isBack[0], way);
            assertFalse(menu.isOpen());
        }
    }
}
