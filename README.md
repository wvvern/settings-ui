# settings-ui

A shared settings UI library for Minecraft mods (1.8.9 through 26.3 on Fabric, NeoForge, and Forge), used by [Albedo](https://github.com/wvvern/albedo), [Letterpress](https://github.com/wvvern/letterpress), and [Volume Mixer](https://github.com/wvvern/volume-mixer).

Your mod declares its pages; the library handles layout, rendering, keyboard navigation, narrator support, and undo. It vendors directly into your mod as source so players need no separate dependency, and mods by the same author share a single keybind and home screen.

## Install

Your mod repository needs the same `core`, `modern`, and `legacy` layout and active Stonecutter version:

```bash
python3 tools/sync.py <mod> <commit>
```

This vendors the library into the target mod and updates `settings-ui.lock`. Mods sharing the same `mod_author` in `modern/gradle.properties` are grouped together on the home screen.

## Usage

1. Store settings in an immutable value object with `equals`, wrapped in a `Store`.
2. Implement `InstalledMod` and return its `Pages`:

```java
Page.of(Block.card(
    Row.of(Text.of("lamps.opacity"), Control.slider(opacity, 0, 100, Text::percent))));
```

3. Wire `SettingsMenu`: call `withKey` from an options-load mixin, `share` with your loader's shared map (`FabricLoader.getInstance().getObjectShare()` on Fabric, `MixinService.getGlobalPropertyService()` on NeoForge/Forge; legacy 1.8.9/1.12.2 uses `Launch.blackboard` automatically), `GameSurface.renderState` (on 1.21.6+) with a Mixin `@Accessor("guiRenderState")`, `join` on startup, `tick` on every client tick, and `screen` for your Mod Menu / mods-list config button.
4. Add your UI strings to your language files.

See [Gallery](core/src/harness/java/dev/settingsui/harness/Gallery.java) for a demo covering every control and layout block.

## Limits

Pre-1.0 (`0.x`): the public API may change between releases.

## License

[Apache 2.0](LICENSE). Uses the [Geist](core/src/main/resources/dev/settingsui/internal/draw/LICENSE-Geist.txt) font (OFL 1.1) and [Lucide](core/src/main/resources/dev/settingsui/internal/draw/LICENSE-Lucide.txt) icons (ISC and MIT). Both license files are vendored into your mod; credit both in your notices.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

For build instructions and internals, see [ARCHITECTURE.md](ARCHITECTURE.md) and [RULES.md](RULES.md).
