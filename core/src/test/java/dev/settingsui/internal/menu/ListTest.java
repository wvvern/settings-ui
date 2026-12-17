package dev.settingsui.internal.menu;

import dev.settingsui.api.Block;
import dev.settingsui.api.Button;
import dev.settingsui.api.Control;
import dev.settingsui.api.Icon;
import dev.settingsui.api.Page;
import dev.settingsui.api.Place;
import dev.settingsui.api.Row;
import dev.settingsui.api.Text;
import dev.settingsui.api.Value;
import dev.settingsui.harness.Gallery;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static dev.settingsui.testing.TestMod.mod;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListTest {
    private static final int[][] WINDOWS = {{1280, 720, 2}, {1920, 1080, 3}, {640, 480, 1}, {480, 360, 1}};
    private final Gallery lamps = new Gallery("lamps", "Lamps");
    @TempDir Path folder;
    private TestMenu menu;

    private void open(int[] size, int count, String chosen) {
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= count; i++) names.add("Profile no. " + i);
        menu = new TestMenu(folder, size[0], size[1], size[2], lamps).open("lamps");
        lamps.value("profiles", Collections.<String>emptyList()).set(names);
        lamps.value("profile", "").set(chosen);
        menu.menu().go("profiles");
        menu.frame();
    }

    private Hit part(String id) {
        Hit hit = menu.menu().state.hit(id);
        assertNotNull(hit, id);
        return hit;
    }

    private boolean isInList(String row) {
        Hit hit = part(row + "/row");
        return hit.y >= part("scroll").y - 8 && hit.y + hit.h <= part("New profile/0").y - Sizes.GAP + 1;
    }

    @Test
    void theButtonsStayInViewAndTheChosenRowIsShown() {
        for (int[] size : WINDOWS) {
            open(size, 40, "Profile no. 30");
            Hit add = part("New profile/0");
            Sizes s = new Sizes(size[0], size[1], 0);
            assertTrue(add.y + add.h <= s.pageY() + s.pageH() - s.bottom + 0.1f, size[0] + "");
            assertTrue(isInList("Profile no. 30"), size[0] + "");
            assertEquals(Collections.emptyList(), menu.menu().overlaps());
            menu.move("Profile no. 30/row").wheel(-100);
            assertTrue(isInList("Profile no. 1"), size[0] + "");
            menu.wheel(100);
            assertTrue(isInList("Profile no. 40"), size[0] + "");
            assertEquals(add.y, part("New profile/0").y);
            Hit bar = part("scroll"), row = part("Profile no. 40/row"), dots = part("Profile no. 40/0");
            assertTrue(dots.x + dots.w <= bar.x && bar.x + bar.w <= row.x + row.w + 1, "the bar lies over the row and beside its parts");
        }
    }

    @Test
    void aShortListIsAsHighAsItsRows() {
        open(WINDOWS[0], 2, "Profile no. 1");
        assertNull(menu.menu().state.hit("scroll"));
        Hit last = part("Profile no. 2/row");
        assertEquals(last.y + last.h + Sizes.GAP, part("New profile/0").y, 2);
    }

    @Test
    void aNewRowComesIntoView() {
        open(WINDOWS[0], 40, "Profile no. 1");
        menu.click("New profile/0");
        assertTrue(isInList("Profile 100"));
    }

    @Test
    void manyNewRowsDoNotMoveTheList() {
        open(WINDOWS[0], 40, "Profile no. 1");
        List<String> names = lamps.<List<String>>value("profiles", Collections.emptyList()).get();
        lamps.value("profiles", Collections.<String>emptyList()).set(names.subList(0, 3));
        menu.click("undo");
        assertTrue(isInList("Profile no. 1"));
    }

    @Test
    void theBarShowsOnlyWhenSomethingIsHidden() {
        Row row = Row.of(Text.data("A row"), Control.toggle(Value.of(true)));
        Block empty = Block.empty(Text.data("Nothing here")), card = Block.card(row, row, row, row);
        for (Block[] page : new Block[][] {{}, {empty}, {card}, {card, card}, {empty, card}, {Block.list(Arrays.asList(row, row, row))}}) {
            boolean wasCut = false;
            float free = 1000;
            for (int high = 900; high > 560; high--) {
                Page shown = Page.of(page).bottom(Block.bar(Button.of(Text.data("Add"), () -> { })));
                menu = new TestMenu(folder, 1400, high, 1, mod(path -> shown)).open("mod");
                boolean isCut = menu.menu().state.hit("scroll") != null;
                if (isCut && !wasCut) assertTrue(free < 1.1f, page.length + " blocks, " + high + ": there was room of " + free);
                assertTrue(isCut || !wasCut, "what is hidden once stays hidden");
                wasCut = isCut;
                Sizes s = new Sizes(1400, high, 0);
                Hit add = part("Add/0");
                free = s.pageY() + s.pageH() - s.bottom - add.y - add.h;
                assertTrue(free > -0.1f, page.length + " blocks, " + high);
            }
        }
    }

    @Test
    void theEndOfAListIsReachedAtEveryWidth() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Value<String> picked = Value.of("a");
            rows.add(Row.of(Text.data("A row " + i), Control.picker(picked, Arrays.asList("a", "b", "c"), Text::data),
                Control.picker(picked, Arrays.asList("a", "b", "c"), Text::data), Control.toggle(Value.of(true)), Control.color(Value.of(-1))));
        }
        for (int wide = 480; wide < 1300; wide += 4) {
            menu = new TestMenu(folder, wide, 480, 1, mod(path -> Page.of(Block.card(rows)).bottom())).open("mod");
            Hit bar = part("scroll");
            menu.move("scroll").wheel(1000);
            Hit last = part("A row 29/row");
            assertTrue(last.y + last.h <= bar.y + bar.h + 8, wide + "");
        }
    }

    @Test
    void theKeyboardBringsHiddenRowsIntoView() {
        open(WINDOWS[0], 40, "Profile no. 1");
        for (int i = 0; i < 120; i++) {
            menu.keys("tab");
            String focus = menu.menu().state.focus;
            if (focus == null || !focus.startsWith("Profile no. ")) continue;
            assertTrue(isInList(focus.split("/")[0]), focus);
            if (focus.startsWith("Profile no. 40")) return;
        }
        throw new AssertionError("the last row was never reached");
    }

    @Test
    void whatIsHiddenTakesNoClick() {
        open(WINDOWS[0], 40, "Profile no. 1");
        Hit add = part("New profile/0");
        for (float y = add.y - Sizes.GAP + 1; y < add.y + add.h; y++) {
            Hit hit = menu.menu().state.hitAt(add.x + add.w / 2, y);
            assertTrue(hit == null || hit.id.equals("New profile/0"), hit == null ? "" : hit.id);
        }
    }

    @Test
    void aPageWithOnlyItsTopDoesNotKeepTheScrollOfBefore() {
        Row row = Row.of(Text.data("A row"), Control.toggle(Value.of(true)));
        List<Row> many = Collections.nCopies(30, row);
        Value<Boolean> onlyTop = Value.of(false);
        Page full = Page.of(Block.card(many)), top = Page.of().top(Block.card(Row.of(Text.data("Only"), Control.toggle(onlyTop))));
        menu = new TestMenu(folder, 1280, 720, 2, mod(
            Arrays.asList(Place.of(Text.data("Full"), Icon.BOX, "full"), Place.of(Text.data("Top"), Icon.BOX, "top")),
            path -> path.get(0).equals("top") || onlyTop.get() ? top : full)).open("mod", "full");
        menu.wheel(300);
        assertTrue(menu.menu().scroll(0, 0, 9999) > 0);
        menu.click("place/top").wheel(300);
        assertEquals(0, menu.menu().scroll(0, 0, 9999));
        menu.click("place/full").wheel(300);
        onlyTop.set(true);
        menu.tick().wheel(300);
        assertEquals(0, menu.menu().scroll(0, 0, 9999));
    }
}
