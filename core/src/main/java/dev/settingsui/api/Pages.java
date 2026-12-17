package dev.settingsui.api;

import java.util.List;

public interface Pages {
    Store<?> store();

    List<Place> places();

    Page page(List<String> path);
}
