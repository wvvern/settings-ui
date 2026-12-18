package dev.settingsui.internal.menu;

import dev.settingsui.api.Block;
import dev.settingsui.api.Button;
import dev.settingsui.api.Control;
import dev.settingsui.api.Icon;
import dev.settingsui.api.Image;
import dev.settingsui.api.InstalledMod;
import dev.settingsui.api.Menu;
import dev.settingsui.api.Page;
import dev.settingsui.api.Pages;
import dev.settingsui.api.Place;
import dev.settingsui.api.Popup;
import dev.settingsui.api.Row;
import dev.settingsui.api.Settings;
import dev.settingsui.api.Store;
import dev.settingsui.api.Text;
import dev.settingsui.api.Value;
import dev.settingsui.internal.meet.Meeting;
import dev.settingsui.internal.port.Blur;
import dev.settingsui.internal.port.MouseButtons;
import dev.settingsui.internal.text.JsonObject;
import dev.settingsui.testing.TestMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the new modder-facing features, new Lucide icons, editing polish, and hardened API invariants. */
class PolishAndFeaturesTest {
    @TempDir Path folder;

    @Test
    void apiInvariantsHold() {
        assertThrows(NullPointerException.class, () -> Text.of(null));
        assertNotEquals(Text.data("null"), Text.of("null", "null"));
        assertThrows(IllegalArgumentException.class, () -> new Image(0, 4, new int[0]));
        assertThrows(IllegalArgumentException.class, () -> new Image(-2, -2, new int[4]));
        assertThrows(NullPointerException.class, () -> Popup.ask(Text.data("ok"), Text.data("h"), "", null));
        assertThrows(NullPointerException.class, () -> Popup.askChecked(Text.data("ok"), Text.data("h"), "", null));
        assertThrows(NullPointerException.class, () -> Popup.ask(null, Text.data("h"), "", s -> true));
        assertThrows(IllegalArgumentException.class, () -> Control.slider(Value.of(0.0), 10, 0, 1, Text::number));
        assertThrows(IllegalArgumentException.class, () -> Control.slider(Value.of(0.0), 0, 10, 0, Text::number));
        assertThrows(IllegalArgumentException.class, () -> Control.slider(Value.of(0.0), -Double.MAX_VALUE, Double.MAX_VALUE, 1, Text::number));
        assertThrows(IllegalArgumentException.class, () -> Control.seeThrough(Control.toggle(Value.of(true))));

        Control opaque = Control.color(Value.of(0xFF112233));
        Control alpha = Control.seeThrough(opaque);
        assertNotEquals(opaque, alpha);

        assertFalse(MouseButtons.isDownIn(0xFFFFFFFF, 32));
        assertNull(JsonObject.string("\"ok\" trailing"));
        assertEquals("ok", JsonObject.string("\"ok\"  "));

        Meeting meeting = new Meeting(new ConcurrentHashMap<>(), (msg, err) -> { });
        assertEquals(Collections.emptyList(), meeting.usesOf(null));

        Blur<Object> blur = new Blur<Object>() {
            @Override protected Object make(int w, int h) { return new Object(); }

            @Override protected void free(Object picture) { }

            @Override protected void copy(Object from, Object to) { }
        };
        assertThrows(IllegalArgumentException.class, () -> blur.use(0, 100, 10));
        assertThrows(IllegalArgumentException.class, () -> blur.use(100, 100, 0));
    }

    @Test
    void valuePartDelegatesEdit() {
        Value<int[]> whole = Value.of(new int[] {1, 2});
        Value<Integer> first = whole.part(a -> a[0], (a, v) -> new int[] {v, a[1]});
        first.edit(n -> n + 5);
        assertEquals(6, first.get());
        assertEquals(2, whole.get()[1]);
    }

    @Test
    void editSupportsWordJumpAndSelection() {
        Edit.Field field = new Edit.Field("hello world foo", false, Edit.SHORT, s -> true);
        Edit edit = new Edit("f", field);
        edit.moveTo(edit.text.length());
        edit.key(Keys.LEFT, true, false);
        assertEquals(12, edit.at);
        edit.key(Keys.RIGHT, false, true);
        edit.key(Keys.RIGHT, false, true);
        assertTrue(edit.hasSelection());
        assertEquals("fo", edit.selected());
        edit.insert("ba");
        assertEquals("hello world bao", edit.text);
        edit.key(Keys.BACKSPACE, true, false);
        assertEquals("hello world o", edit.text);

        // Ctrl+A from caret 0 followed by Shift+Left shrinks selection from the end cleanly.
        edit.moveTo(0);
        edit.selectAll();
        assertEquals(edit.text.length(), edit.at);
        edit.key(Keys.LEFT, false, true);
        assertEquals("hello world ", edit.selected());
    }

    private InstalledMod demoMod(AtomicBoolean closed, AtomicBoolean toggled, AtomicReference<String> accepted) {
        Store<Boolean> store = Store.of(new Settings<Boolean>() {
            private boolean state;

            @Override public Boolean now() { return state; }

            @Override public void show(Boolean next) { state = next; }

            @Override public boolean keep() { return true; }

            @Override public void left() { closed.set(true); }
        });
        return new InstalledMod() {
            @Override public String id() { return "demo"; }

            @Override public Text name() { return Text.data("Demo"); }

            @Override public Icon icon() { return Icon.SPARKLES; }

            @Override public boolean isOn() { return true; }

            @Override public void turn(boolean on) { }

            @Override
            public Pages pages(Menu menu) {
                return new Pages() {
                    @Override public Store<?> store() { return store; }

                    @Override
                    public List<Place> places() {
                        return Collections.singletonList(Place.of(Text.data("Showcase"), Icon.SUN, "main"));
                    }

                    @Override
                    public Page page(List<String> path) {
                        Button retry = Button.of(Text.data("Retry"), () -> menu.sayError(Text.data("Reload failed"))).icon(Icon.REFRESH);
                        Button validated = Button.opens(Text.data("Validate"), () -> Popup.askChecked(Text.data("Save"), Text.data("Name"), "",
                            s -> {
                                if (s.trim().isEmpty()) return Text.data("Name cannot be empty");
                                accepted.set(s);
                                return null;
                            })).icon(Icon.LOCK);
                        return Page.of(
                            Block.notice(Icon.ALERT, Text.data("Some fonts failed to load."), retry),
                            Block.card(
                                Row.of(Text.data("Subtitle row"), Control.toggle(Value.of(true).withBase(() -> false)))
                                    .subtitle(Text.data("Quiet explanation beneath the row title."))
                                    .tip(Text.data("Localized hover tooltip")),
                                Row.of(Text.data("Locked option"), Control.toggle(new Value<Boolean>() {
                                    @Override public Boolean get() { return toggled.get(); }

                                    @Override public void set(Boolean v) { toggled.set(Boolean.TRUE.equals(v)); }
                                })).disabled(Text.data("Locked while Fast Render is enabled")),
                                Row.of(Text.data("Playback"),
                                    Button.of(Text.data("Stop"), () -> { }).small(Icon.STOP),
                                    validated)),
                            Block.preview(Block.Size.LOW, (canvas, w, h) -> {
                                canvas.fill(0, 0, w, h, 0xFF1A1B26);
                                String label = "Zenith N / E / S / W";
                                int tw = canvas.textWidth(label);
                                canvas.text(label, (w - tw) / 2, h / 2, 0xFFD5DCF7);
                            }));
                    }
                };
            }
        };
    }

    @Test
    void newFeaturesRenderAndBehaveCleanly() throws IOException {
        AtomicBoolean closed = new AtomicBoolean();
        AtomicBoolean toggled = new AtomicBoolean(false);
        AtomicReference<String> accepted = new AtomicReference<>("");
        InstalledMod mod = demoMod(closed, toggled, accepted);

        TestMenu menu = new TestMenu(folder, 1280, 720, 1, mod);
        menu.open("demo", "main").time += 200;
        menu.frame();
        assertEquals(Collections.emptyList(), menu.menu().overlaps());
        assertEquals(Collections.emptyList(), menu.menu().cuts());
        menu.save("showcase-features");

        // Clicking a disabled row's toggle must not change its value.
        menu.click("Locked option/0");
        assertFalse(toggled.get());

        // Clicking Retry triggers red error toast.
        menu.click("Some fonts failed to load./0");
        assertEquals("Reload failed", menu.menu().notice());
        menu.save("showcase-error-toast");

        // Validated popup shows inline error on empty input, clears error on typing, then accepts valid input.
        menu.click("Playback/1").click("form/take");
        menu.save("showcase-validated-error");
        assertEquals("", accepted.get());
        menu.type("Custom");
        assertNull(menu.menu().state.over.error);
        menu.keys("enter");
        assertEquals("Custom", accepted.get());

        // Also verify 640x480 compact layout fits with zero overlaps/cuts.
        TestMenu small = new TestMenu(folder, 640, 480, 1, mod);
        small.open("demo", "main").time += 200;
        small.frame();
        assertEquals(Collections.emptyList(), small.menu().overlaps());
        assertEquals(Collections.emptyList(), small.menu().cuts());

        // Closing the menu triggers Settings.left().
        menu.click("close");
        assertTrue(closed.get());
    }

    @Test
    void allIconsLoadAndRender() {
        TestMenu menu = new TestMenu(folder, 1280, 720, 1, demoMod(new AtomicBoolean(), new AtomicBoolean(), new AtomicReference<>("")));
        menu.open("demo", "main").frame();
        for (Icon icon : Icon.values()) menu.menu().host.painter.icon(icon, 0, 0, 16, -1);
        assertTrue(Icon.values().length >= 48);
    }
}
