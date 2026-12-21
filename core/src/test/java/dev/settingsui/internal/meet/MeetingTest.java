package dev.settingsui.internal.meet;

import dev.settingsui.api.Icon;
import dev.settingsui.api.InstalledMod;
import dev.settingsui.api.Menu;
import dev.settingsui.api.Pages;
import dev.settingsui.api.Text;
import org.junit.jupiter.api.Test;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MeetingTest {
    private final Map<Object, Object> place = new ConcurrentHashMap<>();
    private final List<String> calls = new ArrayList<>();
    private final List<String> logged = new ArrayList<>();
    private final Meeting meeting = new Meeting(place, (text, error) -> logged.add(text));

    private final class FakeMod implements InstalledMod {
        private final String id;
        private boolean on = true;

        FakeMod(String id) {
            this.id = id;
        }

        @Override public String id() { return id; }

        @Override public Text name() { return Text.data(id.toUpperCase(Locale.ROOT)); }

        @Override public Icon icon() { return Icon.TYPE; }

        @Override public boolean isOn() { return on; }

        @Override public void turn(boolean to) { on = to; }

        @Override public Pages pages(Menu menu) { throw new AssertionError(); }

        @Override public Map<Text, String> keys() { return Collections.singletonMap(Text.data(id + " on, off"), "key.keyboard.f6"); }
    }

    private String shown;

    private void join(String... ids) {
        for (String id : ids) meeting.add(new FakeMod(id), back -> calls.add("open " + id), () -> calls.add("home of " + id), () -> id.equals(shown),
            () -> () -> calls.add("origin of " + id));
    }

    private void put(String id, Object... keysAndValues) {
        Map<String, Object> entry = new HashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) entry.put((String) keysAndValues[i], keysAndValues[i + 1]);
        place.put(id, entry);
    }

    private static Supplier<String> named(String name) { return () -> name; }

    private static <T> Consumer<T> nothing() { return ignored -> { }; }

    private static RuntimeException thrown() { throw new NoSuchMethodError("another version of the game"); }

    private String names() {
        StringBuilder names = new StringBuilder();
        for (Meeting.Mod mod : meeting.mods()) names.append(mod.name).append(' ');
        return names.toString().trim();
    }

    @Test
    void modsAreInTheSameOrderWhoeverJoinedFirst() {
        join("b", "c", "a");
        assertEquals("A B C", names());
    }

    @Test
    void theSwitchReachesTheMod() {
        join("a");
        Meeting.Mod mod = meeting.mods().get(0);
        assertTrue(mod.isOn());
        assertTrue(mod.turn(false));
        assertFalse(mod.isOn());
    }

    @Test
    void theKeysOfAllModsAreKnown() {
        join("b", "a");
        put("odd", "keys", (Supplier<Object>) () -> Collections.singletonMap(1, "key.keyboard.f6"));
        put("thrown", "keys", (Supplier<Object>) MeetingTest::thrown);
        put("none", "keys", (Supplier<Object>) () -> Collections.singletonMap("nothing", null));
        put("changing", "keys", (Supplier<Object>) () -> new AbstractMap<String, String>() {
            @Override public Set<Entry<String, String>> entrySet() { throw new ConcurrentModificationException(); }
        });
        assertEquals(Arrays.asList("a on, off", "b on, off"), meeting.usesOf("key.keyboard.f6"));
        assertEquals(Collections.emptyList(), meeting.usesOf("key.keyboard.f7"));
    }

    @Test
    void aCopyWithoutAnIconThatThisOneKnowsGetsTheUsualOne() {
        join("a");
        put("b", "name", named("B"), "open", nothing());
        put("c", "name", named("C"), "open", nothing(), "icon", "FROM_THE_FUTURE");
        put("d", "name", named("D"), "open", nothing(), "icon", 7);
        List<Icon> icons = new ArrayList<>();
        for (Meeting.Mod mod : meeting.mods()) icons.add(mod.icon);
        assertEquals(Arrays.asList(Icon.TYPE, Icon.SLIDERS, Icon.SLIDERS, Icon.SLIDERS), icons);
    }

    @Test
    void theNewestCopyDrawsTheHomePageAndEqualOnesGoById() {
        join("b", "a");
        meeting.openHome();
        put("z", "name", named("Z"), "open", nothing(), "home", (Runnable) () -> calls.add("home of z"), "version", Meeting.VERSION + 1);
        meeting.openHome();
        assertEquals(Arrays.asList("home of a", "home of z"), calls);
    }

    @Test
    void aHomePageThatThrowsGivesWayToTheNext() {
        join("a", "b");
        put("z", "home", (Runnable) MeetingTest::thrown, "version", Integer.MAX_VALUE);
        meeting.openHome();
        assertEquals(Collections.singletonList("home of a"), calls);
        assertEquals(Collections.singletonList("Mod z failed in settings menu callback \"home\""), logged);
    }

    @Test
    void whatThrowsHurtsNobodyElseAndIsLoggedOnce() {
        join("a");
        put("x", "name", (Supplier<String>) () -> thrown().toString(), "open", nothing());
        put("y", "name", named("Y"), "open", (Consumer<Runnable>) back -> thrown(), "on", (BooleanSupplier) () -> thrown() == null,
                "turn", (Consumer<Boolean>) to -> thrown());
        for (int i = 0; i < 2; i++) {
            assertEquals("A Y", names());
            Meeting.Mod y = meeting.mods().get(1);
            assertNull(y.isOn());
            assertFalse(y.turn(true));
            assertFalse(y.open(() -> { }));
        }
        assertEquals(4, logged.size());
    }

    @Test
    void missingPartsAndWrongTypesAreSkipped() {
        join("a");
        place.put(7, new HashMap<>());
        place.put("text", "no map");
        put("empty");
        put("unnamed", "name", named(""), "open", nothing());
        put("null", "name", named(null), "open", nothing());
        put("wrong", "name", "a String", "open", nothing());
        put("closed", "name", named("Closed"));
        put("plain", "name", named("Plain"), "open", nothing(), "on", true, "version", "9", "home", "x", "a key from the future", 1);
        assertEquals("A Plain", names());
        assertNull(meeting.mods().get(1).isOn());
        meeting.openHome();
        assertEquals(Collections.singletonList("home of a"), calls);
    }

    @Test
    void theEntryHasOnlyTypesOfTheJdk() {
        join("a");
        Map<?, ?> entry = (Map<?, ?>) place.get("a");
        assertEquals(new TreeSet<>(Arrays.asList("version", "name", "icon", "open", "on", "turn", "home", "keys", "picture", "shows", "origin")),
                new TreeSet<>(entry.keySet()));
        assertTrue(entry.get("version") instanceof Integer && entry.get("name") instanceof Supplier && entry.get("open") instanceof Consumer);
        assertTrue(((Supplier<?>) entry.get("keys")).get() instanceof Map);
        assertTrue(entry.get("on") instanceof BooleanSupplier && entry.get("turn") instanceof Consumer && entry.get("home") instanceof Runnable);
    }

    @Test
    void oneCopyKnowsThatAMenuOfAnotherOneIsOpen() {
        join("a", "b");
        put("old", "name", named("Old"), "open", nothing());
        put("broken", "name", named("Broken"), "open", nothing(), "shows", (BooleanSupplier) () -> {
            throw thrown();
        });
        assertFalse(meeting.isShown());
        shown = "b";
        assertTrue(meeting.isShown());
    }

    @Test
    void theRealIconComesFromTheJar() {
        join("a", "lamps");
        put("old", "name", named("Old"), "open", nothing());
        put("wrong", "name", named("Wrong"), "open", nothing(), "picture", (Supplier<String>) () -> "icon.png");
        List<Integer> sizes = new ArrayList<>();
        for (Meeting.Mod mod : meeting.mods()) sizes.add(mod.picture() == null ? 0 : mod.picture().length);
        assertEquals(0, sizes.get(0));
        assertTrue(sizes.get(1) > 0);
        assertEquals(Arrays.asList(0, 0), sizes.subList(2, 4));
    }

    @Test
    void allCopiesGetTheSamePlace() {
        assertSame(SharedPlace.mods(), SharedPlace.mods());
        Map<Object, Object> shared = new ConcurrentHashMap<>();
        try {
            SharedPlace.use(shared);
            assertSame(shared, SharedPlace.mods());
        } finally {
            SharedPlace.use(null);
        }
    }
}
