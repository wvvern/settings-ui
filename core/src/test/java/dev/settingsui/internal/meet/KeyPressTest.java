package dev.settingsui.internal.meet;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyPressTest {
    private final KeyPress key = new KeyPress();

    @Test
    void aHeldKeyIsOnePressAlsoWhenTheGameCountsItsRepeats() {
        assertTrue(key.pressed(true, true, false));
        assertFalse(key.pressed(true, true, false));
        assertFalse(key.pressed(false, true, false));
        assertFalse(key.pressed(false, false, false));
        assertTrue(key.pressed(false, true, false));
    }

    @Test
    void aTapBetweenTwoTicksIsAPressEachTime() {
        assertTrue(key.pressed(true, false, false));
        assertTrue(key.pressed(true, false, false));
        assertFalse(key.pressed(false, false, false));
    }

    @Test
    void theKeyThatClosesTheMenuDoesNotOpenItAgain() {
        assertTrue(key.pressed(true, true, false));
        assertFalse(key.pressed(false, false, true));
        assertFalse(key.pressed(false, true, false), "it went down in the menu and closed it");
        assertFalse(key.pressed(false, true, false));
        assertFalse(key.pressed(false, false, false));
        assertTrue(key.pressed(false, true, false));
    }
}
