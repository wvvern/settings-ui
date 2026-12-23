# Changelog

## 0.3.1

- Support Minecraft 26.4 and 26.4.1.

## 0.3.0

- Add `Row.italic()` backed by vector oblique glyph shear in `Letters.draw`.

## 0.2.1

- Replace JMX MBean cross-mod sharing with loader-provided shared registries (`FabricLoader.getObjectShare()` on Fabric/Quilt, Mixin `IGlobalPropertyService` on NeoForge/Modern Forge, and `Launch.blackboard` on Legacy Forge).
- Store `letters.bin` uncompressed so JAR deflate handles compression natively without runtime `GZIPInputStream`.
- Replace `GameSurface`'s reflective `GuiRenderState` lookup with an explicit Mixin accessor hook on 1.21.6+.
- Simplify internal menu layout, input, popup, and icon path helpers.

## 0.2.0

- Frosted Studio Glass styling across all six themes with brighter top outline borders, crisp surface hierarchy, and proportional slider knobs.
- New modder APIs: `Block.notice`, `Page.sideTab`, `Page.tabAction`, `Row.subtitle`, `Row.tip`, `Row.disabled`, `Popup.askChecked`, `Popup.pasteChecked`, `Menu.sayError`, `Button.disabled`, and `Canvas.text` / `Canvas.textWidth`.
- Eight new Lucide vector icons (`ALERT`, `FILTER`, `INFO`, `LOCK`, `MOON`, `REFRESH`, `STOP`, `SUN`) backed by a pure-Python SVG baker.
- Hardened keyboard navigation, text selection/clipboard/undo editing, popup focus handling, disabled control state, and linear-time multiline wrapping.
- A new look, with six themes, for every window size: smooth text and icons, and boxes of square pixels, whatever the GUI scale is.
- Pages are made of blocks, rows and controls. Every page of a mod must be written anew; `Block` and `Control` list them.
- The menu fades in within a tenth of a second.
- The inventory key closes the menu too, and every way to close it leads to the screen from which it was opened.
- Every line and corner of the menu has one pixel size. `Canvas.pixel` is for the boxes that a mod draws itself.
- A click anywhere on a row with a switch turns it.
- `Page.bottom` keeps buttons in view below a long list, which then scrolls by itself.
- A right click on a row, or Delete, resets it.
- Gone: the page Changes, pictures of profiles, the scale and the opacity of the menu, and the old themes. A saved old theme becomes Tokyo Night, which is also the usual one now.
- The window and what opens over it let 20 % of the game through, blurred. Where that is impossible they are opaque.
- The first page shows the real icon of each mod, which is the file `<id>-icon.png` at the top of its jar.

## 0.1.0

Not released yet. The first version, for Albedo, Letterpress and Volume Mixer.
