package dev.settingsui.internal.menu;

import dev.settingsui.api.Block;
import dev.settingsui.api.Control;
import dev.settingsui.api.Drawing;
import dev.settingsui.api.Page;
import dev.settingsui.api.Row;
import dev.settingsui.api.Text;
import dev.settingsui.api.Value;
import dev.settingsui.harness.Gallery;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import static dev.settingsui.testing.TestMod.mod;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RowTest {
    @TempDir Path folder;
    private TestMenu menu;

    private boolean has(String part) { return menu.menu().parts().containsKey(part); }

    private TestMenu row(Row row) {
        menu = new TestMenu(folder, 1280, 720, 2, mod(path -> Page.of(Block.card(row))));
        return menu.open("mod");
    }

    private TestMenu pressName() {
        Hit row = menu.menu().state.hit("a/row");
        return menu.pressAt((row.x + 50) / 2, (row.y + row.h / 2) / 2);
    }

    @Test
    void aClickAnywhereOnARowTurnsItsSwitchOnce() {
        Value<Boolean> on = Value.of(false);
        Value<Integer> number = Value.of(1);
        row(Row.of(Text.data("a"), Control.slider(number, 0, 100, Text::percent), Control.toggle(on)));
        pressName();
        assertFalse(on.get(), "not before the button is free");
        menu.release();
        assertTrue(on.get());
        menu.click("a/1");
        assertFalse(on.get(), "the switch itself");
        menu.click("a/0");
        assertFalse(on.get(), "the slider keeps its click");
        assertFalse(number.get() == 1);
        assertEquals("a, switch, Off", menu.menu().parts().get("a/row"));
    }

    @Test
    void theRowsAndThePictureChangeInTheSameFrame() {
        for (boolean moves : new boolean[] {false, true}) {
            Value<Boolean> on = Value.of(false);
            Set<String> seen = new LinkedHashSet<>();
            boolean[] rows = {false};
            Drawing picture = (canvas, w, h) -> seen.add(rows[0] + " " + on.get());
            menu = new TestMenu(folder, 1280, 720, 2, mod(path -> {
                rows[0] = on.get();
                Row a = Row.of(Text.data("a"), Control.toggle(on)), b = Row.of(Text.data("b"), Control.toggle(Value.of(true)));
                return Page.of(on.get() ? Block.card(a, b) : Block.card(a))
                    .top(moves ? Block.moving(Block.Size.LOW, picture) : Block.preview(Block.Size.LOW, picture));
            }));
            menu.open("mod").click("a/0");
            assertTrue(has("b/row"));
            menu.click("a/0");
            assertFalse(has("b/row"));
            assertEquals(new LinkedHashSet<>(Arrays.asList("false false", "true true")), seen);
        }
    }

    @Test
    void aDragOrAScrollThatStartsOnARowDoesNotTurnItsSwitch() {
        Value<Boolean> on = Value.of(false);
        row(Row.of(Text.data("a"), Control.toggle(on)));
        float[] row = menu.menu().middleOf("a/row");
        pressName().drag(row[0], row[1]).release();
        assertFalse(on.get());
        pressName().wheel(1).release();
        assertFalse(on.get());
        menu.press("a/row").drag(row[0] + 1, row[1]).release();
        assertTrue(on.get(), "a hand is never quite still");
    }

    @Test
    void theArrowOfAGroupOpensItAndItsNameTurnsTheSwitch() {
        Value<Boolean> on = Value.of(false);
        row(Row.of(Text.data("a"), Control.toggle(on)).inside(Row.of(Text.data("b"), Control.toggle(Value.of(true)))));
        pressName().release();
        assertTrue(on.get());
        assertFalse(has("b/0"));
        menu.click("a/inside");
        menu.time += 5000;
        assertNull(menu.frame().menu().tip(), "the name stands beside it");
        assertTrue(has("b/0"));
        assertTrue(on.get());
    }

    @Test
    void aRowWithASwitchIsLitUnderTheMouseButNotOverItsOtherControls() {
        row(Row.of(Text.data("a"), Control.slider(Value.of(1), 0, 100, Text::percent), Control.toggle(Value.of(false))));
        menu.time += 200;
        Hit row = menu.menu().state.hit("a/row");
        int x = (int) row.x + 150, y = (int) (row.y + row.h / 2), usual = menu.move(0, 0).pixel(x, y);
        assertEquals(usual, menu.move("a/0").pixel(x, y));
        int lit = menu.move("a/1").pixel(x, y);
        assertFalse(lit == usual);
        assertEquals(lit, menu.press("a/1").pixel(x, y));
    }

    @Test
    void aClickOnTheRowOfAModDoesNotTurnIt() {
        Gallery other = new Gallery("other", "Other mod");
        menu = new TestMenu(folder, 1280, 720, 2, other);
        menu.home().click("other/row");
        assertTrue(other.isOn());
    }

    @Test
    void anItalicRowDrawsDistinctPixelsFromAnUprightRow() {
        for (boolean chosen : new boolean[]{false, true}) {
            TestMenu upright = new TestMenu(folder, 1280, 720, 2,
                mod(path -> Page.of(Block.list(Arrays.asList(Row.of(Text.data("Sample")).chosen(chosen))))));
            upright.open("mod");
            upright.time += 200;
            upright.frame();
            TestMenu italic = new TestMenu(folder, 1280, 720, 2,
                mod(path -> Page.of(Block.list(Arrays.asList(Row.of(Text.data("Sample")).chosen(chosen).italic())))));
            italic.open("mod");
            italic.time += 200;
            italic.frame();
            Hit hit = upright.menu().state.hit("Sample/row");
            int diffs = 0;
            for (int y = (int) hit.y; y < (int) (hit.y + hit.h); y++) {
                for (int x = (int) hit.x; x < (int) (hit.x + 260); x++) {
                    if (upright.pixel(x, y) != italic.pixel(x, y)) diffs++;
                }
            }
            assertTrue(diffs > 20, "chosen=" + chosen);
        }
    }
}
