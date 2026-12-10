# CanvasCraft (`canvascraft-mod`)

A **Minecraft 1.21.1 (NeoForge & Fabric) & 1.20.1 (Forge & Fabric)** in-game **16×16 Pixel Art Block Editor** backed by a **1024×1024 Dynamic GPU Texture Atlas** (up to **4,096 custom textures in 1 draw call**), **6-side individual texturing**, a **Live 3D Cube Preview**, and **TrueAnti** shadowless integration.

![CanvasCraft Studio](./docs/screenshots/canvascraft_02_pixel_editor.png)

## Features
- **Zero-Overhead GPU Atlas**: All custom painted blocks share a single `1024×1024` `DynamicTexture` with neighbor face culling.
- **6-Side Individual Texturing**: Paint `All` faces at once or each side (`N / S / W / E / U / D`) individually, with automatic content-hash deduplication.
- **Live 3D Cube Preview**: Rotatable real-time 3D preview inside the editor showing normal shading or **TrueAnti Shadowless** mode.
- **Pro Studio Tools**:
  - `Pen`, `Fill`, `Line`, `Rect`, `Select` (marquee drag + arrow-key move/wrap-nudge), `Shade` (darken/lighten), `Noise`, `Pick` (eyedropper).
  - **9-Step Hue-Shifted Shade Ramp**, 6 curated **Palette Presets** + `Sampled` slot, `FlipH`, `FlipV`, `Rot90`, `Undo`/`Redo` (`Ctrl+Z`/`Ctrl+Y`).
  - **Block Texture & Palette Sampler**: `Shift+Right-Click` any Vanilla or modded block with the **Pixel Brush** to import its `16×16` texture or 16-color palette for easy remixing.
- **TrueAnti & Mod Integrations**: Toggleable `Light (0/15)` and `TrueAnti Shadowless`, conditional `TrueAnti` recipes, **JEI**, **Jade**, **FramedBlocks**, and **Copycats+**.

![CanvasCraft Gallery](./docs/screenshots/canvascraft_01_gallery.png)

## Commands & Build
- `/canvascraft showcase` — builds an 8-block Pixel Art Gallery Wall (top: shaded, bottom: TrueAnti shadowless).
```bash
./gradlew build
./gradlew runVisualTest
```

## Supported Versions & Modloaders

| Minecraft | Loaders | Java | Release Asset |
|---|---|---|---|
| **1.21.1** | NeoForge, Fabric | 21 | `canvascraft-1.21.1-neoforge.jar`, `canvascraft-1.21.1-fabric.jar` |
| **1.20.1** | Forge, Fabric | 17 | `canvascraft-1.20.1-forge.jar`, `canvascraft-1.20.1-fabric.jar` |

> **Install**: Download the JAR matching your Minecraft version and modloader from [GitHub Releases](https://github.com/sayore/canvascraft-mod/releases) and place it in your `mods/` folder (client & server). Fabric builds require **Fabric API**.

## Building All Targets
```bash
./build-matrix.sh        # Builds all 4 targets (1.21.1 NeoForge/Fabric + 1.20.1 Forge/Fabric)
./collect-jars.sh        # Collects all 4 JARs + SHA256SUMS.txt into dist/
```
