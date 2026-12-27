# Performance patches for Minecraft 26.3

The [26.4.1 performance module](PERFORMANCE-26.4.1.md), bound to the mod versions of the Vanilla Finest 26.3 pack
(27 December 2026). Read and checked against the 26.3 pack's files; **not tried in the game**.

The settings are the same: `performance.enabled=false` in `config/modpack-patches.properties` switches everything
off, and each change has a switch of its own (`performance.<key>=false`). Each change applies only to the exact
class files named below. With any other version of a mod it stays off and says so in the log. The module is off
while `vf_frame_trials` is installed.

In the log: `26.3 performance mixins selected`, then `Applied performance patch` as the classes load, and for the
preloads `Flight preload resolved`, `Warm FXAA` and `Warm terrain`.

## The fifteen on 26.3

| # | Key | 26.3 | Bound to | Difference from 26.4.1 |
|---|---|---|---|---|
| 1 | `sodium` | on | Sodium 0.9.3-beta.1 | none: `NativeBuffer` and its reference class are the same files as in 0.9.4 |
| 2 | `readiness` | on | Sodium 0.9.3-beta.1 | none: `ChunkTracker` and `ChunkStatus` are the same files |
| 3 | `touch` | on | Touch'n Motion 1.0.5 for 26.3 | none: the two classes are the same files; 26.3 also makes a new render state for every entity on every frame |
| 4 | `skylight` | on | Minecraft 26.3 | none in the code. `ChunkSkyLightSources` is the same file; `LevelChunk` and `ChunkAccess` differ in other methods, and the packet method calls `initializeLightSources` once, as on 26.4.1 |
| 5 | `cameraSections` | on | Minecraft 26.3 | none: the four classes are the same files |
| 6 | `bbeSlots` | on | Better Block Entities 1.5.1 | none: the shelf and campfire managers are the same files; the game's list, shelf and campfire classes differ in methods the scan does not use |
| 7 | `campfireSmokeLightFilter` | on | LambDynamicLights 4.13.1, AsyncParticles 26.3.5.1-alpha.1 | none in the code. The hooked class and the two mixins are the same files as in 4.14.1; the main class differs only by its debug screen entries; AsyncParticles' tick class is the same file |
| 8 | `sodiumDrainNotify` | on | Sodium 0.9.3-beta.1 | none: `SharedBufferArena.continueEmptying` has the same code (0.9.4 only moved the closing of buffers into methods of their own) |
| 9 | `sodiumDrainBudget` | on | Sodium 0.9.3-beta.1 | none: same method, `DefragBudget` is the same file, `BufferArena.stride` exists |
| 10 | `irisBatchGuard` | on | Iris 1.11.7, Sodium 0.9.3-beta.1 | none: Iris' `MixinRenderRegion` has the same code as in 1.12.5, and Sodium's `RenderRegion` differs only in its static start |
| 11 | `skyFadePipelines` | part of 14 | | On 26.3 Presentation Tweaks rewrites Sodium's terrain shader itself, so Sky Fade has no pipelines of its own. The terrain preload prepares the pipelines with Sky Fade in them. The key does nothing here |
| 12 | `airHazePipeline` | not ported | | Atmospherics 2.6.9 for 26.3 has no air haze renderer. Its haze is an ordinary particle layer, and which pipeline draws it under AsyncParticles was not found by reading. The key does nothing here |
| 13 | `fxaaPreload` | on | Minecraft 26.3, Presentation Tweaks 1.0.0 (27 Dec) | the same loader call. The resource check names 26.3's effect file and its vertex shader (`minecraft:core/screenquad`) |
| 14 | `terrainPipelines` | on, written for 26.3 | Sodium 0.9.3-beta.1, and when installed Iris 1.11.7, Presentation Tweaks 1.0.0, CBBG 1.5.0 | see below |
| 15 | `flightClasses` | on | Minecraft 26.3 | none: all nine class names exist (Elytra Contrails 1.6.12) |

## Terrain preload on 26.3

Sodium 0.9.4 has a pipeline factory (`SodiumTerrainPipelines`) and six variants (three passes, with and without the
mask). Sodium 0.9.3 has neither: its chunk renderer builds one pipeline per pass on first use
(`ShaderChunkRenderer.compileProgram`) and keeps it in a static map that every renderer shares. The preload asks
that same method for the three pipelines, through a renderer object that is never drawn with. Its constructor only
stores the vertex type, so nothing is created on the graphics card. A world's renderer then finds the same three
objects in the map.

26.3 compiles one program per pipeline (no render pass layouts). CBBG adds its float variant at the moment a pass
binds a pipeline. The preload asks CBBG's own lookup for the main target, as that moment does, when the main target
is a float target at load; otherwise only the base pipeline is prepared and the log says `float=false`.

Skipped, as on 26.4.1: with a shader pack on, with Improved Transparency on, and on a backend other than Vulkan or
OpenGL.

## What was checked

- All 73 class checksums and the three FXAA resource checksums against the files of the 26.3 pack (downloaded by the
  pack's own `.pw.toml` files).
- The 18 performance mixins against the game and all 147 jars of the pack: every target, shadow, accessor and
  injection point is found; the list of findings is the same as for the file the pack has now.
- The three bytecode rewrites (readiness loop, shelf and campfire slot scans, Iris guard) run on the real 26.3 class
  files: rewritten, a second run refuses, ASM's verifier passes, and the listings equal those of the 26.4.1 classes.
- Other mods of the pack on the hooked classes: Fancy World Animations and ModernFix add code at the end of the
  chunk packet method, Tweakeroo hooks other methods of `SectionUpdateTracker`, Remove Reloading Screen wraps the post
  chain loader, CBBG hooks the pipeline cache, Iris reads the vertex format in Sodium's `createShader` (the same
  value for every renderer). None redirects a hooked call.

Not checked: anything in the game; frame times; whether the float variant prepared at load is the one a world's first
frame asks for (it depends on the main target being the same float format then); the Essential edition.
