package dev.settingsui.api;

public interface Settings<S> {
    S now();

    void show(S next);

    boolean keep();

    default void left() {}
}
