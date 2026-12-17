package dev.settingsui.internal.page;

import dev.settingsui.api.Settings;
import dev.settingsui.api.Value;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryTest {
    private static final List<String> HERE = Collections.singletonList("blocks"), THERE = Collections.singletonList("sky");
    private boolean refuses;
    private String state = "";
    private int kept, left;
    private boolean canSave = true;

    private final History<String> store = new History<>(new Settings<String>() {
        @Override public String now() { return state; }

        @Override public void show(String next) { state = refuses ? "from the file" : next; }

        @Override
        public boolean keep() {
            kept++;
            return canSave;
        }

        @Override public void left() { left++; }
    });

    private void gesture(Object kind, List<String> path, String... states) {
        store.begin(kind, path);
        for (String next : states) store.set(next);
        store.end();
    }

    @Test
    void aDragIsOneStepAndIsSavedOnce() {
        gesture(null, HERE, "1", "2", "3");
        gesture(null, THERE, "4");
        assertEquals(2, kept);
        assertTrue(store.undo());
        assertEquals("3", state);
        assertEquals(THERE, store.path());
        assertTrue(store.undo());
        assertEquals("", state);
        assertEquals(HERE, store.path());
        assertFalse(store.undo());
        assertTrue(store.redo());
        assertTrue(store.redo());
        assertEquals("4", state);
        assertFalse(store.redo());
    }

    @Test
    void aStepThatTheModRefusesForAnOutsideChangeCannotWriteOverIt() {
        gesture(null, HERE, "1");
        refuses = true;
        gesture(null, HERE, "2");
        refuses = false;
        assertEquals("from the file", state);
        assertFalse(store.canUndo());
        gesture(null, HERE, "3");
        store.undo();
        assertEquals("from the file", state);
    }

    @Test
    void aDragBackToItsStartIsNoStep() {
        gesture(null, HERE, "1", "");
        assertFalse(store.canUndo());
    }

    @Test
    void gesturesOfOneKindInARowAreOneStep() {
        gesture("arrows on a", HERE, "1");
        gesture("arrows on a", HERE, "2");
        gesture("arrows on b", HERE, "3");
        assertEquals(3, kept);
        store.undo();
        assertEquals("2", state);
        store.undo();
        assertEquals("", state);
    }

    @Test
    void theSameRowOnTwoPagesIsTwoSteps() {
        gesture("arrows on a", HERE, "1");
        gesture("arrows on a", THERE, "2");
        store.undo();
        assertEquals("1", state);
    }

    @Test
    void arrowsAfterAnUndoAreANewStep() {
        gesture("arrows", HERE, "1");
        store.undo();
        gesture("arrows", HERE, "2");
        gesture("arrows", HERE, "3");
        store.undo();
        assertEquals("", state);
    }

    @Test
    void anEditOutsideOfTheMenuIsAStepOfItsOwn() {
        store.set("1");
        store.edit(now -> now + "2");
        assertEquals(2, kept);
        store.undo();
        assertEquals("1", state);
    }

    @Test
    void aChangeFromOutsideWinsAndUndoStartsAgain() {
        gesture(null, HERE, "1");
        store.begin(null, HERE);
        store.edit(now -> now + "2");
        state = "file";
        store.edit(now -> now + "3");
        store.end();
        assertEquals("file3", state);
        store.undo();
        assertEquals("file", state);
        assertFalse(store.canUndo());
    }

    @Test
    void aNewChangeEndsRedoAndOldStepsFallOut() {
        for (int i = 0; i < History.STEPS + 5; i++) store.set("" + i);
        store.undo();
        store.set("other");
        assertFalse(store.redo());
        int steps = 0;
        while (store.undo()) steps++;
        assertEquals(History.STEPS, steps);
    }

    @Test
    void undoAlwaysLeadsBackToTheStart() {
        Random random = new Random(1);
        for (int run = 0; run < 200; run++) {
            state = "start";
            while (store.undo()) continue;
            state = "start";
            for (int i = 0; i < 30; i++) {
                int what = random.nextInt(4);
                if (what == 0) store.undo();
                else if (what == 1) store.redo();
                else gesture(random.nextBoolean() ? null : random.nextInt(2), HERE, "" + random.nextInt(3), "" + random.nextInt(3));
            }
            while (store.undo()) continue;
            assertEquals("start", state);
        }
    }

    @Test
    void arrowsThereAndBackAreNoStep() {
        gesture("arrows", HERE, "1");
        gesture("arrows", HERE, "");
        assertFalse(store.canUndo());
    }

    @Test
    void anUndoInADragLeavesTheRestOfItOneStep() {
        store.begin(null, HERE);
        store.set("1");
        store.undo();
        int before = kept;
        for (int i = 0; i < 3; i++) store.set("more" + i);
        store.end();
        assertEquals(before + 1, kept);
        store.undo();
        assertFalse(store.canUndo());
    }

    @Test
    void theFileCanBringTheStartBackDuringADrag() {
        store.begin(null, HERE);
        store.set("1");
        state = "";
        store.end();
        assertFalse(store.canUndo());
    }

    @Test
    void aStepStaysWhenTheModFails() {
        boolean[] fails = {false};
        History<String> other = new History<>(new Settings<String>() {
            @Override public String now() { return state; }

            @Override
            public void show(String next) {
                if (fails[0]) throw new IllegalStateException();
                state = next;
            }

            @Override
            public boolean keep() {
                if (fails[0]) throw new IllegalStateException();
                kept++;
                return true;
            }

            @Override public void left() { left++; }
        });
        other.set("1");
        fails[0] = true;
        assertThrows(IllegalStateException.class, other::undo);
        fails[0] = false;
        assertTrue(other.undo());
        other.begin(null, HERE);
        other.set("2");
        fails[0] = true;
        assertThrows(IllegalStateException.class, other::left);
        assertEquals(1, left);
        fails[0] = false;
        int before = kept;
        other.left();
        assertEquals(before + 1, kept);
    }

    @Test
    void aFailedSaveIsToldAndDoneWithTheNextChange() {
        canSave = false;
        store.set("1");
        assertFalse(store.isSaved());
        canSave = true;
        store.begin(null, HERE);
        store.end();
        assertTrue(store.isSaved());
        assertEquals(2, kept);
    }

    @Test
    void leavingSavesAndTellsTheMod() {
        store.begin(null, HERE);
        store.set("1");
        store.left();
        assertEquals(Arrays.asList(1, 1), Arrays.asList(kept, left));
    }

    @Test
    void aPartOfAValueHasItsPartOfTheBase() {
        Value<String> all = store.withBase(() -> "ab");
        Value<Character> second = all.part(s -> s.length() < 2 ? null : s.charAt(1), (s, c) -> s.substring(0, 1) + c);
        state = "ab";
        assertFalse(second.isChanged());
        second.set('c');
        assertEquals("ac", state);
        assertTrue(second.isChanged());
        second.reset();
        assertEquals("ab", state);
        assertFalse(store.isChanged());
    }
}
