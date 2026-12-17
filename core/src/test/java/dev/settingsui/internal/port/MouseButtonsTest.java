package dev.settingsui.internal.port;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MouseButtonsTest {
    @Test
    void theNamesOfTheGameAreTheNumbersOfGlfw() {
        assertEquals(0, MouseButtons.of("key.mouse.left"));
        assertEquals(1, MouseButtons.of("key.mouse.right"));
        assertEquals(2, MouseButtons.of("key.mouse.middle"));
        assertEquals(3, MouseButtons.of("key.mouse.4"));
        assertEquals(8, MouseButtons.of("key.mouse.9"));
        assertEquals(15, MouseButtons.of("key.mouse.16"));
    }

    @Test
    void whatIsNoButtonOfTheMouseIsMinusOne() {
        for (String id : new String[] {null, "key.keyboard.e", "key.mouse.", "key.mouse.2", "key.mouse.17", "key.mouse.x", "key.mouse.-4"}) {
            assertEquals(-1, MouseButtons.of(id), id);
        }
    }

    @Test
    void sdlHasTheMiddleButtonBeforeTheRightOne() {
        int left = 1, middle = 1 << 1, right = 1 << 2, fourth = 1 << 3;
        assertTrue(MouseButtons.isDownIn(left, 0));
        assertTrue(MouseButtons.isDownIn(right, 1));
        assertTrue(MouseButtons.isDownIn(middle, 2));
        assertTrue(MouseButtons.isDownIn(fourth, 3));
        assertFalse(MouseButtons.isDownIn(right, 2));
        assertFalse(MouseButtons.isDownIn(left | middle | right | fourth, -1));
    }
}
