package dev.settingsui.internal.page;

import dev.settingsui.api.Value;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ControlDataTest {
    @Test
    void aMixedWholeNumberCanBeEdited() {
        Value<Integer> mixed = new Value<Integer>() {
            private Integer now;

            @Override public Integer get() { return now; }

            @Override public void set(Integer next) { now = next; }
        };
        ControlData.numbers(mixed).edit(now -> now == null ? 3.0 : now + 1);
        assertEquals(3, mixed.get());
    }
}
