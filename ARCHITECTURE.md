# Architecture

Mods declare immutable page trees; the library handles layout, rendering, and input in immediate-mode style.

| Folder | Contents |
|--------|----------|
| `core/` | Full UI engine in plain Java 8, with no Minecraft or loader imports |
| `modern/` | Adapter for 1.16.5 to 26.4, built with Stonecutter |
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

- Each mod vendors its own package-relocated copy (possibly at different versions). Copies discover each other via a JDK-only map (`Meeting`) stored in the loader's shared registry (`FabricLoader.getObjectShare()` on Fabric/Quilt, Mixin `IGlobalPropertyService` on NeoForge/Modern Forge, and `Launch.blackboard` on Legacy Forge), and the newest version renders the shared home screen. Shared theme settings live in `config/settings-ui/<mod_author>.json`.
- Why vendoring instead of Jar-in-Jar (`include`): Forge 1.8.9, 1.12.2, 1.16.5, and 1.17.1 have no native Jar-in-Jar mechanism; shading un-relocated packages crashes Forge 1.17.1-1.20.4 JPMS module layers with split-package errors; `SettingsMenu` keeps single-mod static state per relocated copy; pre-1.0 (`0.x`) vendoring isolates host mods from breaking API changes across mixed mod versions; and host mod CI builds 39 jars standalone without a published multi-version Maven artifact for `settings-ui`.
- `letters.bin` is stored uncompressed inside the repository and JAR so ZIP deflate compresses it natively without runtime `GZIPInputStream`. Regenerate it deterministically with `python3 tools/bake.py <geist-ttf-folder>`.
- One UI unit equals one physical pixel up to 1300x860 and scales up above that, independent of Minecraft's GUI scale.
- Draw commands emit hit regions (`Hit`), so click targets always match rendered geometry.
