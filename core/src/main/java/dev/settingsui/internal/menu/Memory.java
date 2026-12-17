package dev.settingsui.internal.menu;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Memory {
    List<String> path;
    float scroll, side;
    final Set<String> open = new HashSet<>();
}
