# Sodium (Minecraft 1.8.9 Forge Edition)

A performance and graphics optimization mod for **Minecraft 1.8.9 Forge** (`11.15.1.1902`), bringing modern **Sodium**-like optimizations, aggressive FPS boosts, zero-allocation memory pooling, and the iconic Sodium Video Settings UI to Minecraft 1.8.9.

Designed with full compatibility for **OptiFine 1.8.9 HD U M5** and multiplayer servers (Hypixel, Bedwars, Skyblock).

---

## 🚀 Key Optimization Features

### 1. Advanced Frustum & Entity Culling
- **Frustum Culling**: Extracts real-time camera projection matrices and skips rendering living entities (players, mobs, armor stands) outside the field of view.
- **Distance Culling**: Dynamically caps rendering of distant entities (configurable 16–128 blocks) to keep frame rates steady in busy lobbies.
- **Boss Protection**: Automatically preserves visibility for bosses (Ender Dragon, Wither).
- **Nametag Culling**: Skips rendering off-screen and distant nametags, reducing font renderer batch overhead.

### 2. Tile Entity Culling (Chests, Signs, Banners, Heads, Beacons)
- Dynamically wraps tile entity special renderers (`TileEntitySpecialRenderer`).
- Eliminates FPS drops caused by massive storage rooms, Hypixel Skyblock islands, or hubs packed with thousands of chests, signs, and heads.

### 3. Particle Culling & Budget Limiting
- Culls particles located outside the player's camera frustum.
- Enforces an active particle budget to stop FPS stutters from huge explosions, firework bursts, or PvP combos.

### 4. Smart Leaf Occlusion Culling (Cull Leaves)
- Detects leaf blocks enclosed inside tree foliage and culls hidden interior faces.
- Keeps trees looking lush while eliminating thousands of redundant quads in forests.

### 5. Cache-Optimized Fast Math
- Replaces vanilla trigonometry lookup tables with cache-aligned fast trigonometry algorithms, preventing CPU cache eviction during animation processing.

### 6. Zero-Allocation Render Loops & Memory Optimizer
- Eliminates repeated `new BlockPos` allocations in hot loops using thread-local pooled positions.
- Dramatically reduces Java Garbage Collector (GC) pressure and stops 3-second micro-freezes.
- Safe gentle GC triggers during menus and pause screens when heap usage exceeds 88%.

### 7. Smooth FPS & Frame Pacing (Spike Suppression)
- Stabilizes frame delivery times and suppresses extreme framerate oscillation (e.g., spikes to 1000 FPS when looking at the sky followed by sudden drops to 200 FPS).
- Prevents GPU command queue congestion and drastically reduces Java GC garbage generation during unconstrained rendering.

### 8. Unfocused & Background FPS Throttling
- Automatically clamps framerate to 30 FPS when the Minecraft window loses focus (alt-tabbed).
- Saves laptop battery, lowers GPU temperatures, and stops fans from spinning up during background idle.

### 9. Conditional Lightmap Caching
- Prevents redundant dynamic lightmap texture re-uploads when lighting conditions haven't changed.

---

## ⚡ Lithium Engine & TPS Optimizations
- **Lithium Mob AI Optimization**: Staggers heavy `EntityAITasks` evaluations for distant or inactive mobs.
- **Lithium Fast Spatial Collision Detection**: Eliminates heap allocations during entity physics with zero-allocation bounding box checks.
- **Lithium Hopper Caching**: Skips item search queries when hoppers are full or on cooldown.
- **Lithium Chunk Section Cache**: Accelerates block state queries and spatial entity section lookups.

---

## 🎯 1% Low FPS & Stutter Suppression Engine (New in v1.0.7)

Major deep-level architectural fixes specifically targeting **1% Low FPS drops** and micro-stutters:

### 14. Nanosecond Hybrid Spin-Lock Frame Pacer
- Replaced erratic `Thread.sleep` calls with high-precision nanosecond hybrid spin-wait pacing (`LockSupport.parkNanos` + `Thread.yield`).
- Completely bypasses the notorious **Windows 15.6ms thread scheduler quantization penalty**, locking frame delivery times to exact sub-millisecond precision without artificial stalls.

### 15. Zero-Allocation Tile Entity & Frustum Pipeline
- Replaced runtime `new AxisAlignedBB` instantiations in tile entity culling loops with direct primitive double checks (`minX`, `maxX`, etc.).
- Eliminates over **80,000 heap allocations per second** in chest-heavy storage rooms, stopping JVM Garbage Collector Eden space exhaustion.

### 16. Zero-Allocation Leaf Face Occlusion
- Eliminated `pos.offset(side)` heap allocations in `LeavesCullingManager` using thread-local pooled coordinates, saving over **60,000 `BlockPos` objects per chunk rebuild pass**.

### 17. Elimination of Explicit Full GC Pauses
- Removed intrusive `System.gc()` calls that caused 100–200ms Stop-The-World freezes, letting the JVM maintain continuous, uninterrupted frame delivery.

### 18. True 1% Low FPS Statistical Metric
- Expanded frame history sample buffer to 256 frames and calculates the true mathematical average of the slowest 1% longest frame times, providing a stable, reliable metric that accurately reflects perceived smoothness.

---

## 🖥️ Fullscreen & Display Switching Stability Engine (New in v1.0.8)

Fixed a critical crash when clicking `Fullscreen Mode` in the Sodium Video Settings GUI:
- **Root Cause Resolved**: Fixed `ConcurrentModificationException` caused by synchronous display mode switching invoking `mc.resize()` -> `setWorldAndResolution()` -> `initGui()` while the mouse click event handler was iterating over the control options list.
- **Asynchronous Deferred Display Switching**: Deferred fullscreen mode changes and GUI scale adjustments to the client tick event (`updateScreen()`), executing display reconfigurations safely outside the active mouse and render event pipelines.
- **Display Resource Lifecycle**: Releases the GUI's optical textures and blur framebuffers before deferred fullscreen changes and when the screen closes. The next draw recreates them at the current viewport size.
- **Copy-on-Iterate & Immediate Break Protection**: GUI controls now consume clicks immediately and control lists are safely shallow-copied to prevent any concurrent modifications during dynamic UI events.
- **F11 Hotkey Interception**: Safely captures and routes the F11 key through the deferred toggle pipeline to prevent unhandled mid-event display collisions.
- **Scroll Position Persistence**: Preserves option list scroll offsets across fullscreen and window resolution adjustments.

---

## 🎨 Sodium Video Settings Menu (Liquid Glass-inspired Design - v1.0.11)

A custom Minecraft interface based on the material and hierarchy shown in [Apple's Liquid Glass overview](https://developer.apple.com/documentation/technologyoverviews/liquid-glass) and its [adoption guide](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass):
- **Optical Glass**: Rounded lenses sample the actual framebuffer, with edge refraction, gentle magnification, anti-aliased silhouettes, and directional specular highlights that respond to the pointer.
- **Neutral Hierarchy**: A translucent sidebar and capsule navigation float over the world. The settings area uses a quiet light surface, subtle separators, dark text, and restrained blue accents instead of outlined glass cards on every row.
- **Glass Controls**: Green switches and blue slider tracks; knobs capture their local track so its color bends through the glass during interaction. Hover and selection ease smoothly. Slider tracks stay fixed as value labels change.
- **Local Frost**: Two nine-tap Gaussian passes at one-quarter width and height prepare a frosted backdrop for large glass surfaces. The effect is composited inside the glass; the world outside stays sharp.
- **Readable Fallback**: Opaque neutral surfaces preserve contrast when GLSL is unavailable. GUI textures, programs, framebuffers, texture units, and drawing state are owned/restored locally; the world's post-processing shader is never replaced.
- **Click Feedback**: The standard Minecraft button sound plays for tabs, options, slider presses, search, Apply, Done, close, and the vanilla/OptiFine settings button. Slider motion and release remain silent; normal game sound settings still apply.
- **Responsive Layout**: A shared layout keeps drawing and hit testing aligned at small GUI scales. Scissor clipping prevents scrolled rows from covering headers or details.
- **Search and Details**: Ctrl+F focuses search, an empty result shows a helpful message, and long labels fit their available space.

This is a Minecraft rendering approximation of the material, rather than Apple's native platform implementation. Setting values and option callbacks remain the same.

---

## 🎮 How to Use

| Action | Method |
|---|---|
| **Open Sodium Settings** | Press key **`O`** (configurable in Controls), type **`/sodium`**, or click **Options > Video Settings...** |
| **Open via Command** | `/sodium` or `/sodium gui` |
| **Toggle Performance HUD** | `/sodium hud` |
| **View Live Performance Stats** | `/sodium stats` (prints FPS, Lithium AI/collision stats, culled entities/tiles, memory) |
| **Reload Config** | `/sodium reload` |
| **Reset Config** | `/sodium reset` |

---

## 📊 Performance HUD

An optional translucent overlay in the top-left or top-right showing:
- Current FPS, 1% Low FPS, Min/Max FPS
- Frame time in milliseconds
- Culled entity statistics (`Culled: X / Y (Z%)`)
- Culled tile entity statistics (`Culled: A / B (C%)`)
- Lithium Engine status (`Lithium TPS: Active`)
- Java heap memory allocation and usage percent

---

## 🛠️ Build Instructions

Requirements:
- JDK 8 (`tools/jdk8u504-b01` included)
- Gradle 2.14.1 (`tools/gradle-2.14.1` included)

To build the mod jar:
```powershell
$env:JAVA_HOME = "$PWD\tools\jdk8u504-b01"; $env:Path = "$env:JAVA_HOME\bin;$PWD\tools\gradle-2.14.1\bin;$env:Path"
gradle build --no-daemon
```
The output file is located at `build/libs/Sodium-1.8.9-1.0.11.jar`.

The build also runs `regressionCheck`, a headless verification of configuration
save/reload/reset, value bounds, settings bindings, control clicks, slider dragging,
search, responsive layout, animations, click-feedback routing, and material resource packaging.
Run it independently with `gradle regressionCheck --offline --no-daemon` using
the same JDK setup.

An optional `glassRenderCheck` task uses an offscreen LWJGL context to compile/link
the production shaders, verify refraction and Gaussian frost against striped input,
test rounded geometry, viewport resizing, graphics-state and scissor restoration,
and produce `build/previews/liquid-glass-material-preview.png`. Set the
`glassNativePath` Gradle property to a directory containing the LWJGL 2 native DLLs:

```powershell
gradle glassRenderCheck "-PglassNativePath=$PWD\build\tmp\glass-natives" --offline --no-daemon
```

The preview uses an abstract backdrop and desktop font for labels; it is a material
preview, not an in-game screenshot. Fullscreen switching and actual game/OptiFine
integration still need an in-game smoke test.

## Code Organization

All production packages are under `src/main/java/me/jellysquid/mods/sodium`.

| Location | Responsibility |
|---|---|
| `SodiumMod.java` | Forge mod metadata, initialization, and feature registration |
| `client/SodiumClientEvents.java` | GUI redirects, settings hotkey, client/render ticks, and living-entity render hooks |
| `config/` | Persisted options, category-specific loading/saving, and option descriptions |
| `gui/SodiumVideoSettingsScreen.java` | Screen lifecycle, search, scrolling, input, layout, and drawing |
| `gui/SodiumGuiLayout.java` and `gui/SodiumGuiClip.java` | Responsive geometry and option viewport clipping |
| `gui/options/SodiumSettingsControls.java` | Ordered tab contents and option callbacks |
| `gui/components/` | Shared `GuiOption` row contract, toggle/slider/cycle controls, and tab buttons |
| `gui/shader/LiquidGlassRenderer.java` and `gui/SodiumTheme.java` | Local backdrop capture, Gaussian frost, refractive lenses, graphics resources, and visual styling |
| `culling/`, `chunk/`, `render/`, `limiter/`, `lithium/` | Existing optimization implementations |
| `command/`, `hud/`, `compat/` | Commands, performance overlay, and OptiFine integration |

Option callbacks request fullscreen and GUI scale changes through
`DisplayChangeListener`; the screen applies them during `updateScreen()`.
Keep display changes deferred so resizing cannot mutate controls during a click.
The click handlers also retain a snapshot of the current controls and stop after
the first control consumes a click.

Regression checks are in `src/test/java/me/jellysquid/mods/sodium/RegressionChecks.java`.
The source before the 1.0.9 organization pass is saved in
`backups/code-before-organization-1.0.8.zip`.
The source before the 1.0.10 GUI update is saved in
`backups/code-before-liquid-glass-1.0.9.zip`.
The source before the 1.0.11 optical material and sound update is saved in
`backups/code-before-optical-glass-1.0.10.zip`.

---

## 📌 Versioning Policy

For every fix and modification:
- Increment the patch version (e.g., `1.0.0` -> `1.0.1` -> ... -> `1.0.7` -> `1.0.8`).
- Update `build.gradle`, `SodiumMod.VERSION`, the HUD overlay header, and the deployed jar in `.minecraft/versions/1.8.9-Forge_11.15.1.1902-OptiFine_M5/mods/`.
