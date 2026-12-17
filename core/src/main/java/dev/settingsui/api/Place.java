package dev.settingsui.api;

import dev.settingsui.internal.page.PlaceData;

public interface Place {
    static Place of(Text name, Icon icon, String... path) { return new PlaceData(name, icon, path); }

    Place gap();

    Place first();
}
