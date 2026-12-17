# Architecture

Mods declare immutable page trees; the library handles layout, rendering, and input in immediate-mode style.

| Folder | Contents |
|--------|----------|
| `core/` | Full UI engine in plain Java 8, with no Minecraft or loader imports |
| `modern/` | Adapter for 1.16.5 to 26.3, built with Stonecutter |
| `legacy/` | Adapter for Forge 1.8.9 and 1.12.2 |
| `tools/` | Lint, API checks, and `sync.py` (vendors the library into mods) |

`modern/` and `legacy/` are separate Gradle builds because no single toolchain supports both 1.8.9 and 26.x. The adapters contain no mixins or loader API calls; host mods provide those hooks.

## Render and input flow

```mermaid
flowchart LR
    A[Mod Pages] --> B[internal.menu: layout and input] --> C[internal.draw: primitives] --> D[game adapter]
    B -- edit --> E[Store: undo stack] --> F[Mod config]
```

The menu rebuilds the active page after every input event and at 4 Hz, so pages need no change listeners and the host mod remains the single source of truth for its config.

## Where to look

| Area | Location |
|------|----------|
| Public API and entry point | `api`, `SettingsMenu` in `game` |
| Layout, controls, home screen | `internal.menu`: `MenuView`, `Rows`, `Controls` |
| Text, icons, and shapes | `internal.draw` |
| Undo history | `internal.page` |
| Themes | `internal.theme` |
| Cross-mod discovery | `internal.meet` |
| Adapter ports | `internal.port` |
| Example mod | `core/src/harness`: `Gallery` |

## Good to know

- Each mod vendors its own package-relocated copy (possibly at different versions). Copies discover each other via a JDK-only map (`Meeting`), and the newest version renders the shared home screen.
- One UI unit equals one physical pixel up to 1300x860 and scales up above that, independent of Minecraft's GUI scale.
- Draw commands emit hit regions (`Hit`), so click targets always match rendered geometry.
