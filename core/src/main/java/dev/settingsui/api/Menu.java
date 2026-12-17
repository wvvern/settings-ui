package dev.settingsui.api;

public interface Menu {
    void go(String... path);

    void edit(String id);

    void say(Text text);

    void sayWithUndo(Text text);
}
