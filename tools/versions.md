# What changed in which Minecraft version

| Version | What changed |
|---------|--------------|
| `1.17` | Shaders draw, and the alpha test is gone; a texture is bound by its place; `InputConstants` has the mouse buttons |
| `1.18` | The list of keys is a screen of its own (only the test code) |
| `1.19` | `Component.literal` in place of `TextComponent`; the narrator belongs to `Minecraft` |
| `1.20` | Screens get `GuiGraphics` in place of `PoseStack` |
| `1.20.2` | The wheel has two directions; `renderBackground` gets the mouse and the part of the tick |
| `1.21` | New names in vertices and buffers; `ResourceLocation.fromNamespaceAndPath` |
| `1.21.2` | `GuiGraphics.drawSpecial` draws vertices; `NativeImage.setPixel` takes ARGB |
| `1.21.5` | A `DynamicTexture` has a label; a `CommandEncoder` sends pixels |
| `1.21.6` | Screens fill a list that the game draws later (`GuiRenderState`), two-dimensional poses, the game calls `renderBackground` itself; `saySystemNow` |
| `1.21.9` | Input comes as events; `KeyMapping.Category`; `buildVertices` has no depth; `isKeyDown` takes the window |
| `1.21.11` | `Identifier` in place of `ResourceLocation`; a texture brings its sampler |
| `26.1` | `GuiGraphicsExtractor`, `extractRenderState` and `extractBackground`, `addGuiElement`, `text`; an input method works only between `startTextInput` and `stopTextInput`, and shows what it composes through `preeditUpdated` |
| `26.2` | The open screen belongs to `Gui`; `writeToTexture` takes a whole picture |
| `26.3` | Letters come only between `startTextInput` and `stopTextInput`, which have an owner; `RenderPipeline` moved; `isKeyDown` without a window; the buttons of the mouse come from SDL |
| `26.4` | `TextureResources` replaces `DynamicTexture`, `RenderPipeline` returns to `com.mojang.blaze3d.pipeline`, `ColorTargetState` drops `GpuFormat`, `core/screentriangle` replaces `core/screenquad`, `GuiPipeline` and `RenderPassLayout` replace bare `RenderPipeline` passes, `NativeImage.writeToGpuTexture`, `MouseHandler.getScaledXPos`, `Screen.extractRenderState` and `extractBackground` drop mouse and tick arguments |
