package dev.settingsui.internal.menu;

import dev.settingsui.api.Block;
import dev.settingsui.api.Control;
import dev.settingsui.api.Icon;
import dev.settingsui.api.Image;
import dev.settingsui.api.Page;
import dev.settingsui.api.Place;
import dev.settingsui.api.Row;
import dev.settingsui.api.Text;
import dev.settingsui.api.Value;
import dev.settingsui.harness.Gallery;
import dev.settingsui.internal.port.Surface;
import dev.settingsui.internal.theme.Theme;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static dev.settingsui.testing.TestMod.mod;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuTest {
    private static final int BLUE = 0xFF7AA2F7, RED = 0xFFE53935;
    private final Gallery lamps = new Gallery("lamps", "Lamps"), other = new Gallery("other", "Other mod");
    @TempDir Path folder;
    private TestMenu menu;

    @BeforeEach
    void open() {
        menu = new TestMenu(folder, 1280, 720, 2, lamps, other);
    }

    private String path() { return String.join("/", menu.menu().path()); }

    private Object is(String setting, Object usual) { return lamps.value(setting, usual).get(); }

    private boolean has(String part) { return menu.menu().parts().containsKey(part); }

    private String said(String part) { return menu.menu().parts().get(part); }

    private String lastSaid() { return menu.said.get(menu.said.size() - 1); }

    private String focusAfter(String... keys) {
        menu.keys(keys);
        return menu.menu().focus();
    }

    private Set<String> words() { return menu.menu().state.labels.stream().map(label -> label.whole).collect(Collectors.toSet()); }

    private int uploads() { return (int) menu.calls().stream().filter(call -> call.startsWith("upload")).count(); }

    @Test
    void fromTheFirstPageToAModAndBackInSingleSteps() {
        menu.home().click("lamps/1");
        assertEquals("profiles", path());
        menu.click("place/blocks").click("tab/1").click("1/2");
        assertEquals("blocks/exceptions/1", path());
        menu.keys("escape");
        assertEquals("blocks/exceptions", path());
        menu.click("back");
        assertEquals("blocks", path());
        menu.keys("escape");
        assertEquals("", path());
        menu.keys("escape");
        assertFalse(menu.isOpen());
        assertEquals(1, lamps.left);
        menu.open("lamps");
        assertEquals("blocks", path(), "the menu still knows the page");
    }

    @Test
    void theTrailLeadsBack() {
        menu.open("lamps", "blocks", "exceptions", "1").click("trail/place");
        assertEquals("blocks", path());
        menu.click("mods");
        assertEquals("", path());
        menu.click("close");
        assertFalse(menu.isOpen());
    }

    @Test
    void aModOpensAtThePlaceThatItMarks() {
        List<Place> places = Arrays.asList(Place.of(Text.data("a"), Icon.BOX, "a"), Place.of(Text.data("b"), Icon.BOX, "b").first());
        menu = new TestMenu(folder, 1280, 720, 2, mod(places, path -> Page.of(Block.empty(Text.data("-")))));
        menu.open("mod");
        assertEquals("b", path());
    }

    @Test
    void aPageThatIsGoneGivesWayToTheOneAbove() {
        menu.open("lamps", "blocks", "exceptions", "77");
        assertEquals("blocks/exceptions", path());
        menu.open("lamps", "nowhere", "a", "b");
        assertEquals("profiles", path());
    }

    @Test
    void aPageThatFailsSaysSoAndTheRestWorks() {
        lamps.value("items fail", false).set(true);
        menu.open("lamps", "items").tick().tick();
        assertEquals(1, menu.log.stream().filter(line -> line.contains("a page that fails")).count());
        menu.click("place/main");
        assertEquals("main", path());
    }

    @Test
    void whatFailsWhileItIsDrawnEndsOnlyItsPage() {
        boolean[] fails = {false};
        menu = new TestMenu(folder, 1280, 720, 2, mod(path -> Page.of(Block.rows(5, i -> {
            if (fails[0]) throw new IllegalStateException("a row");
            return Row.of(Text.data("row " + i), Control.toggle(Value.of(true)));
        }))));
        menu.open("mod");
        fails[0] = true;
        menu.tick().keys("down").tick();
        assertEquals(1, menu.log.stream().filter(line -> line.contains("a row")).count());
        fails[0] = false;
        menu.tick();
        assertTrue(has("row 1/0"));
    }

    @Test
    void theModHearsOfEachLeavingAlsoWhenTheGameShowsTheSameScreenAgain() {
        MenuView view = menu.open("lamps").menu();
        menu.close();
        assertEquals(1, lamps.left);
        menu.show(view);
        menu.frame().close();
        assertEquals(2, lamps.left);
    }

    @Test
    void aDragIsOneStepAndIsSavedAtItsEnd() {
        menu.open("lamps", "blocks");
        float[] track = menu.menu().middleOf("Opacity/0");
        menu.press("Opacity/0").drag(track[0] + 5, track[1]).drag(track[0] + 10, 0).drag(-99, 0);
        assertEquals(0, is("blocks Opacity", 100));
        assertEquals(0, lamps.kept);
        menu.release();
        assertEquals(1, lamps.kept);
        menu.click("undo");
        assertEquals(100, is("blocks Opacity", 100));
        assertEquals("blocks", path());
    }

    @Test
    void theRightButtonResetsTheValuesOfARowInOneStep() {
        menu.open("lamps", "blocks").pressRight("Outline/row");
        assertFalse(has("menu/0"), "nothing to reset");
        menu.click("Outline/0").click("color/3").keys("escape").pressRight("Outline/0");
        assertEquals("Reset, button", said("menu/0"));
        menu.click("menu/0");
        assertEquals(0xFF101014, is("blocks outline color", 0xFF101014));
        menu.click("undo");
        assertEquals(0xFFEF4444, is("blocks outline color", 0xFF101014));
        menu.press("Outline/0").release().keys("escape");
        assertEquals("Outline/0", focusAfter("delete", "escape"));
        menu.keys("delete", "enter");
        assertEquals(0xFF101014, is("blocks outline color", 0xFF101014));
    }

    @Test
    void theRightButtonOpensTheDotsOfAThing() {
        menu.open("lamps", "profiles").pressRight("PvP/row");
        assertEquals("Rename, button", said("menu/0"));
        menu.pressRight("PvP/row");
        assertFalse(has("menu/0"), "a second press closes it");
    }

    @Test
    void aColorKeepsItsOpacityAndEscapeClosesThePickerFirst() {
        lamps.value("blocks color", BLUE).set(0x80112233);
        menu.open("lamps", "blocks").click("Color/0").click("color/square");
        int color = (Integer) is("blocks color", 0);
        assertEquals(0x80, color >>> 24);
        assertFalse((color & 0xFFFFFF) == 0x112233);
        menu.click("color/hex").keys("ctrl a").type("#e53935");
        assertEquals(0x80E53935, is("blocks color", 0));
        menu.keys("escape");
        assertFalse(has("color/square"));
        assertEquals("blocks", path());
    }

    @Test
    void onlyAColorThatCanBeSeeThroughHasItsOwnStripForThat() {
        menu.open("lamps", "blocks").click("Color/0");
        assertFalse(has("color/opacity"));
        menu.keys("escape").click("Outline/0").click("color/opacity");
        assertEquals(0x80101014, is("blocks outline color", 0xFF101014));
        assertEquals("Opacity, slider, 50%", said("color/opacity"));
        menu.keys("left");
        assertEquals(0x7D101014, is("blocks outline color", 0));
    }

    @Test
    void aThingOfAListIsCarriedToItsNewPlace() {
        menu.open("lamps", "blocks", "exceptions");
        float[] last = menu.menu().middleOf("3/grip");
        menu.press("1/grip").drag(last[0], last[1] + 5).release();
        List<String> usual = Arrays.asList("1", "2", "3");
        assertEquals(Arrays.asList("2", "3", "1"), is("exceptions", usual));
        menu.click("undo").pressRight("3/row");
        assertEquals("Move up, button", said("menu/0"));
        menu.click("menu/0");
        assertEquals(Arrays.asList("1", "3", "2"), is("exceptions", usual));
    }

    @Test
    void aDeletedThingComesBackWithTheNote() {
        menu.open("lamps", "profiles").click("PvP/0").click("menu/2");
        assertEquals("PvP deleted", menu.menu().notice());
        assertFalse(has("PvP/row"));
        menu.click("undo");
        assertTrue(has("PvP/row"));
        assertNull(menu.menu().notice());
        menu.click("PvP/0").click("menu/2").click("My profile/row");
        assertNull(menu.menu().notice(), "the next change is what Undo takes back");
        menu.click("undo").click("undo").click("PvP/0").click("menu/2");
        menu.time += 5001;
        menu.frame();
        assertNull(menu.menu().notice());
    }

    @Test
    void theNoteStandsInTheBarAndCoversNothing() {
        for (int[] size : new int[][] {{1280, 720}, {640, 480}, {480, 360}}) {
            menu = new TestMenu(folder, size[0], size[1], 2, new Gallery("lamps", "Lamps"), other);
            menu.open("lamps", "profiles").click("PvP/0").click("menu/2").move(0, 0);
            Sizes s = new Sizes(size[0], size[1], 0);
            Hit undo = menu.menu().state.hit("undo");
            Label note = menu.menu().state.labels.stream().filter(label -> label.whole.equals("PvP deleted")).findFirst().orElse(null);
            assertNotNull(note, size[0] + "");
            assertTrue(note.y > s.y && note.y < s.pageY() && note.x + note.w <= undo.x, size[0] + "");
            assertEquals(Collections.emptyList(), menu.menu().overlaps());
            assertTrue(menu.menu().parts().keySet().stream().noneMatch(part -> part.startsWith("note")));
            menu.menu().open(Collections.singletonList("blocks"));
            assertNull(menu.frame().menu().notice(), "another page");
        }
    }

    @Test
    void nothingIsSaidBesideTheMouseOverAnOpenMenu() {
        menu.open("lamps", "profiles").move("PvP/0");
        assertEquals("More", menu.menu().tip());
        menu.click("PvP/0");
        menu.time += 5000;
        menu.frame();
        assertNull(menu.menu().tip());
    }

    @Test
    void aNameIsAskedInASmallForm() {
        menu.open("lamps", "profiles").click("PvP/0").click("menu/0").type("Bed Wars").keys("enter");
        assertTrue(words().contains("Bed Wars"), words().toString());
        menu.click("My profile/0").click("menu/0").keys("backspace").click("form/take");
        assertTrue(has("form/text"), "an empty name is not taken");
        menu.keys("escape");
        assertTrue(words().contains("My profile"));
    }

    @Test
    void aFieldTakesEachLetterAndUndoTakesThemTogether() {
        menu.open("lamps", "sounds").click(firstField()).type("Sound 189");
        assertFalse(has("Sound 0/0"));
        menu.open("lamps", "servers").click(firstField()).type("a.b").type("c");
        assertEquals("a.bc", is("server 1", ""));
        menu.click("undo");
        assertEquals("", is("server 1", ""));
    }

    private String firstField() { return menu.menu().state.hits.stream().filter(hit -> hit.isField).findFirst().get().id; }

    @Test
    void copyAndPasteWorkInAField() {
        menu.clipboard = "Lamp\n\u00a7cpost \ud83d\ude00";
        menu.open("lamps", "servers").click(firstField()).keys("ctrl v");
        assertEquals("Lampcpost \ud83d\ude00", is("server 1", ""));
        menu.keys("ctrl a", "ctrl c", "end", "backspace");
        assertEquals("Lampcpost \ud83d\ude00", menu.clipboard);
        assertEquals("Lampcpost ", is("server 1", ""));
    }

    @Test
    void aNewThingStartsInItsField() {
        menu.open("lamps", "servers").click(addServer()).type("mc.example");
        assertEquals("mc.example", is("server 100", ""));
    }

    private String addServer() {
        return menu.menu().parts().entrySet().stream().filter(part -> part.getValue().equals("Add server, button")).findFirst().get().getKey();
    }

    @Test
    void theGameSendsLettersOnlyWhileAFieldWantsThem() {
        menu.open("lamps", "servers");
        assertFalse(menu.typing);
        menu.click(firstField());
        assertTrue(menu.typing);
        menu.click("place/blocks");
        assertFalse(menu.typing);
    }

    @Test
    void undoOfAStepFromOutsideStaysOnThePage() {
        lamps.value("shadow", 50).set(10);
        menu.open("lamps", "main").click("undo");
        assertEquals("main", path());
        assertEquals(50, is("shadow", 50));
    }

    @Test
    void undoGoesToThePageOfTheStep() {
        menu.open("lamps", "blocks").click("Style/0/2").click("place/main").keys("ctrl z");
        assertEquals("blocks", path());
        assertEquals("Flat", is("blocks style", "Flat"));
        menu.keys("ctrl y");
        assertEquals("Tint", is("blocks style", "Flat"));
    }

    @Test
    void aFailedSaveIsSaidOnce() {
        lamps.canSave = false;
        menu.open("lamps", "blocks").click("Style/0/2");
        assertEquals("Not saved", menu.menu().notice());
        menu.time += 5001;
        menu.frame().click("Style/0/3");
        assertNull(menu.menu().notice());
    }

    @Test
    void aKeyIsCaughtAndItsOtherUsesAreNamed() {
        menu.gameKeys.put("key.keyboard.t", "Chat");
        String part = "Turn Lamps on and off/0";
        menu.open("lamps", "keys").click(part).keys("f8");
        assertEquals("key.keyboard.f8", is("key", ""));
        for (String[] clash : new String[][] {{"t", "Chat"}, {"f9", "Mod settings"}, {"f6", "Turn Other mod on and off"}}) {
            menu.click(part).keys(clash[0]).move("close").move(part);
            assertEquals("Also: " + clash[1], menu.menu().tip());
        }
        menu.click(part).keys("escape");
        assertNull(is("key", ""));
        assertEquals("keys", path());
    }

    @Test
    void theFirstPageTurnsModsAndUndoBringsThemBack() {
        menu.home().click("other/0");
        assertFalse(other.isOn());
        menu.click("undo");
        assertTrue(other.isOn());
        other.failsToTurn = true;
        menu.click("other/0");
        assertEquals("Other mod failed (see log)", menu.menu().notice());
    }

    @Test
    void theThemeIsSavedAndTheKeyCanChange() throws Exception {
        menu.home().click("theme");
        assertEquals("Tokyo Night, chosen", said("menu/0"));
        menu.click("menu/4").click("settingsui.key/0").keys("f10");
        assertEquals("key.keyboard.f10", menu.menuKey);
        String file = new String(Files.readAllBytes(folder.resolve("settings-ui/wvvern.json")), StandardCharsets.UTF_8);
        assertEquals("{\n  \"theme\": \"Nord\"\n}\n", file);
        menu.keys("ctrl z", "ctrl z");
        assertEquals("key.keyboard.f9", menu.menuKey);
        menu.click("theme");
        assertEquals("Tokyo Night, chosen", said("menu/0"));
    }

    @Test
    void tabGoesFromPartToPartAndArrowsChoose() {
        menu.open("lamps", "blocks");
        assertEquals("back", focusAfter("tab"));
        assertEquals("mods", focusAfter("tab"));
        assertEquals("close", focusAfter("tab"));
        assertEquals("place/blocks", focusAfter("tab"));
        assertEquals("tab/0", focusAfter("tab"));
        assertEquals("tab/1", focusAfter("right"));
        assertEquals("blocks/exceptions", path());
        assertEquals("tab/0", focusAfter("left"));
        assertEquals("Style/0/1", focusAfter("tab"));
        assertEquals("Style/0/2", focusAfter("right"));
        assertEquals("Tint", is("blocks style", "Flat"));
    }

    @Test
    void thePlacesOpenWithTheArrows() {
        menu.open("lamps", "main").click("place/main");
        assertEquals("place/sounds", focusAfter("down"));
        assertEquals("sounds", path());
    }

    @Test
    void aSliderTakesStepsAndARunIsOneUndo() {
        menu.open("lamps", "blocks").click("Opacity/0").keys("left", "left", "left");
        int now = (Integer) is("blocks Opacity", 100);
        menu.keys("ctrl z");
        assertEquals(now + 3, is("blocks Opacity", 100));
    }

    @Test
    void aMenuWorksWithKeysAndGivesTheKeyboardBack() {
        menu.home().click("theme").keys("down", "down", "enter");
        assertEquals("theme", menu.menu().focus());
        assertEquals("theme", focusAfter("enter", "escape"));
    }

    @Test
    void aSpaceIsALetterInAField() {
        menu.open("lamps", "sounds").click("Search/0").type("b c").keys("home").type("a ");
        assertEquals("Search, text, a b c", said("Search/0"));
    }

    @Test
    void tabReachesEveryRowInItsOrder() {
        List<Row> first = new ArrayList<>(), second = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            first.add(Row.of(Text.data("L" + i), Control.toggle(Value.of(true))));
            second.add(Row.of(Text.data("R" + i), Control.toggle(Value.of(true))));
        }
        List<String> all = new ArrayList<>();
        for (String side : new String[] {"L", "R"}) for (int i = 0; i < 25; i++) all.add(side + i + "/0");
        List<List<Block>> pages = Arrays.asList(
            Arrays.asList(Block.card(first), Block.preview(Block.Size.HIGH, (canvas, w, h) -> { }), Block.card(second)),
            Collections.singletonList(Block.split(Collections.singletonList(Block.card(first)), Collections.singletonList(Block.card(second)))),
            Arrays.asList(Block.rows(25, first::get), Block.rows(25, second::get)));
        for (List<Block> blocks : pages) {
            menu = new TestMenu(folder, 1280, 720, 3, mod(path -> Page.of(blocks.toArray(new Block[0]))));
            menu.open("mod");
            for (int round = 0; round < 2; round++) assertEquals(all, focused("tab", all.size()));
            focusAfter("tab");
            Collections.reverse(all);
            assertEquals(all, focused("shift tab", all.size()));
            Collections.reverse(all);
        }
    }

    private List<String> focused(String key, int count) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; parts.size() < count && i < count + 20; i++) {
            String now = focusAfter(key);
            if (now.matches("[LR]\\d+/0")) parts.add(now);
        }
        return parts;
    }

    @Test
    void aColorThatIsPickedEndsTheTyping() {
        menu.open("lamps", "blocks").click("Color/0").click("color/hex").keys("ctrl a").type("#e53935").click("color/8");
        Object picked = is("blocks color", null);
        assertNotNull(picked);
        menu.keys("backspace").type("6");
        assertEquals(picked, is("blocks color", null));
    }

    @Test
    void theGroundStaysDarkFromOneMenuToTheNext() {
        menu.home();
        menu.time += 200;
        int dark = menu.frame().pixel(3, 3);
        for (String mod : new String[] {"lamps", "other"}) {
            menu.home();
            menu.time += 200;
            menu.frame().click(mod + "/1");
            assertEquals(dark, menu.pixel(3, 3), mod);
        }
    }

    private int[] grounds() {
        menu.open("lamps", "blocks").time += 200;
        menu.frame();
        return new int[] {menu.pixel(800, 120), menu.pixel(300, 640)};
    }

    @Test
    void aLittleOfTheGameShowsThroughTheWindow() {
        Arrays.fill(menu.world, 0xFF000000);
        int[] dark = grounds();
        Arrays.fill(menu.world, -1);
        int[] light = grounds();
        int window = (light[0] & 255) - (dark[0] & 255), side = (light[1] & 255) - (dark[1] & 255);
        assertTrue(window >= 30 && window <= 38, window + "");
        assertTrue(side >= 14 && side <= 20, side + "");
    }

    @Test
    void theCornersOfTheWindowAreStepsAlsoForTheGameBehindIt() {
        Arrays.fill(menu.world, -1);
        grounds();
        int[] steps = {4, 2, 1, 1, 0};
        for (int i = 0; i < steps.length; i++) {
            int in = 2 * steps[i];
            for (int y : new int[] {50 + 2 * i, 669 - 2 * i}) {
                for (int x : new int[] {190 + in, 1089 - in}) assertTrue((menu.pixel(x, y) & 255) < 100, x + ", " + y);
                for (int x : new int[] {189 + in, 1090 - in}) assertTrue((menu.pixel(x, y) & 255) > 100, x + ", " + y);
            }
        }
    }

    @Test
    void theWindowIsOpaqueWhereTheGameCannotBeBlurred() {
        menu.open("lamps", "blocks");
        menu.stopBlur();
        int[] before = grounds();
        Arrays.fill(menu.world, -1);
        assertArrayEquals(before, grounds());
        assertEquals(0xFF000000 | Theme.ALL.get(0).solid.window & 0xFFFFFF, before[0]);
        assertEquals(Theme.ALL.get(0).solid.side, before[1]);
    }

    @Test
    void aClosedMenuKeepsNoTexture() {
        menu.open("lamps", "blocks");
        assertTrue(menu.textures().contains(Surface.GAME));
        menu.close();
        assertEquals(Collections.emptySet(), menu.textures());
    }

    @Test
    void aFrameWithoutInputOrTickAsksForNothingAndSendsNoPixels() {
        menu.open("lamps", "blocks").frame();
        menu.time += 1000;
        menu.frame().frame();
        int asked = lamps.asked;
        for (int i = 0; i < 10; i++) menu.frame();
        assertEquals(asked, lamps.asked);
        assertEquals(0, uploads());
        assertTrue(menu.calls().size() <= 5, menu.calls().toString());
    }

    @Test
    void whatLiesUnderAMenuDoesNotSeeTheMouse() {
        menu.home();
        menu.time += 200;
        menu.frame().click("theme").move("menu/1").frame();
        int builds = menu.menu().builds();
        menu.move("menu/1").frame();
        assertEquals(builds, menu.menu().builds());
        assertEquals("Dark, button", lastSaid());
    }

    @Test
    void aLongListAsksOnlyForTheRowsInView() {
        Set<Integer> asked = new HashSet<>();
        menu = new TestMenu(folder, 1280, 720, 2, mod(path -> Page.of(Block.rows(5000, i -> {
            asked.add(i);
            return Row.of(Text.data("row " + i), Control.toggle(Value.of(true)));
        }))));
        menu.open("mod");
        assertTrue(asked.size() < 30, asked.size() + " asked");
        menu.press("scroll").drag(0, 9999).release();
        assertNotNull(menu.menu().middleOf("row 4999/0"));
        assertTrue(asked.size() < 60, asked.size() + " asked");
    }

    @Test
    void picturesLeaveTheGameWithThePage() {
        int[] white = new int[100 * 100];
        Arrays.fill(white, -1);
        Image large = new Image(100, 100, white);
        menu = new TestMenu(folder, 1280, 720, 2, mod(path -> Page.of(Block.card(Row.of(Text.data("font")).sample((size, room) -> large)))));
        menu.open("mod");
        assertEquals(1, menu.pictures());
        menu.close();
        assertEquals(0, menu.pictures());
    }

    @Test
    void aPictureThatCannotBeFreedCostsNoChange() {
        menu.open("lamps", "fonts", "add");
        menu.failToFreePictures();
        menu.close();
        assertEquals(1, lamps.left);
        assertEquals(1, menu.log.size(), menu.log.toString());
    }

    @Test
    void everythingThatTakesTheMouseIsNamed() {
        for (List<String> path : Gallery.paths()) {
            menu.open("lamps", path.toArray(new String[0]));
            menu.menu().state.hits.stream().filter(hit -> hit.hasFocus).forEach(hit -> assertFalse(hit.spoken.isEmpty(), path + " " + hit.id));
        }
    }

    @Test
    void theNarratorSaysWhatChangedOnce() {
        menu.open("lamps", "blocks").click("Style/0/0").keys("right").tick().tick();
        assertEquals("Flat, chosen", lastSaid());
        assertEquals(1, Collections.frequency(menu.said, "Flat, chosen"));
    }

    @Test
    void aBarWithoutRoomKeepsTheIconsOfItsButtons() {
        menu = new TestMenu(folder, 640, 480, 2, lamps);
        menu.open("lamps", "fonts", "add");
        assertFalse(words().contains("Open folder"));
        assertTrue(words().contains("Fonts"));
        assertTrue(menu.menu().parts().containsValue("Open folder, button"));
    }
}
