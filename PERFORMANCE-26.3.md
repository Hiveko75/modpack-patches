# Performance patches for Minecraft 26.3

The [26.4.1 performance module](PERFORMANCE-26.4.1.md), bound to the mod versions of the Vanilla Finest 26.3 pack
(27 December 2026). Read and checked against the 26.3 pack's files; **not tried in the game**.

The settings are the same: `performance.enabled=false` in `config/modpack-patches.properties` switches everything
off, and each change has a switch of its own (`performance.<key>=false`). Each change applies only to the exact
class files named below. With any other version of a mod it stays off and says so in the log. The module is off
while `vf_frame_trials` is installed.

In the log: `26.3 performance mixins selected`, then `Applied performance patch` as the classes load, and for the
preloads `Flight preload resolved`, `Warm FXAA` and `Warm terrain`.

### Optional bloom support

With updated Presentation Tweaks, that mod owns FXAA, bloom and their loading times.
The 26.3 bridge in ResourcePreload only performs the existing checked CBBG lookup.
It asks the game's cache for each base before requesting the 16-bit variant, using
the current world view as a format reference. It requires the terrain and FXAA preload
switches, an exact CBBG match and a 16-bit world view. A 32-bit world or missing bridge
leaves those passes to first use. Neither case changes how the picture is drawn.

## Performance switches on 26.3

| # | Key | 26.3 | Bound to | Difference from 26.4.1 |
|---|---|---|---|---|
| 1 | `sodium` | on | Sodium 0.9.3-beta.1 | none: `NativeBuffer` and its reference class are the same files as in 0.9.4. `performance.nativeBuffer=false` leaves out this change alone |
| 2 | `readiness` | on | Sodium 0.9.3-beta.1 | none: `ChunkTracker` and `ChunkStatus` are the same files |
| 3 | `touch` | on | Touch'n Motion 1.0.5 for 26.3 | none: the two classes are the same files; 26.3 also makes a new render state for every entity on every frame |
| 4 | `skylight` | on | Minecraft 26.3 | none in the code. `ChunkSkyLightSources` is the same file; `LevelChunk` and `ChunkAccess` differ in other methods, and the packet method calls `initializeLightSources` once, as on 26.4.1 |
| 5 | `cameraSections` | on | Minecraft 26.3 | none: the four classes are the same files |
| 6 | `bbeSlots` | on | Better Block Entities 1.5.1 or 1.5.2 | none: the shelf and campfire managers are the same files; the game's list, shelf and campfire classes differ in methods the scan does not use |
| 7 | `campfireSmokeLightFilter` | on | LambDynamicLights 4.13.1, AsyncParticles 26.3.5.1-alpha.1 | none in the code. The hooked class and the two mixins are the same files as in 4.14.1; the main class differs only by its debug screen entries; AsyncParticles' tick class is the same file |
| 8 | `sodiumDrainNotify` | on | Sodium 0.9.3-beta.1 | none: `SharedBufferArena.continueEmptying` has the same code (0.9.4 only moved the closing of buffers into methods of their own) |
| 9 | `sodiumDrainBudget` | on | Sodium 0.9.3-beta.1 | none: same method, `DefragBudget` is the same file, `BufferArena.stride` exists |
| 10 | `irisBatchGuard` | on | Iris 1.11.7, Sodium 0.9.3-beta.1 | none: Iris' `MixinRenderRegion` has the same code as in 1.12.5, and Sodium's `RenderRegion` differs only in its static start |
| 11 | `skyFadePipelines` | part of 14 | | On 26.3 Presentation Tweaks rewrites Sodium's terrain shader itself, so Sky Fade has no pipelines of its own. The terrain preload prepares the pipelines with Sky Fade in them. The key does nothing here |
| 12 | `airHazePipeline` | not ported | | The 26.4.1 hook has nothing to hold on to: Atmospherics 2.6.9 for 26.3 has no `AirHazeRenderer`. Its haze does have a pipeline of its own, though, see "Air haze on 26.3" below. The key does nothing here |
| 13 | `fxaaPreload` | on | Minecraft 26.3, Presentation Tweaks 1.0.0 (27 Dec) | the same loader call. The resource check names 26.3's effect file and its vertex shader (`minecraft:core/screenquad`) |
| 14 | `terrainPipelines` | on, written for 26.3 | Sodium 0.9.3-beta.1, and when installed Iris 1.11.7, Presentation Tweaks 1.0.0, CBBG 1.5.0 or 1.5.1 | see below |
| 15 | `flightClasses` | on | Minecraft 26.3 | none: all nine class names exist (Elytra Contrails 1.6.12) |
| 16 | `voxy` | on | Voxy 0.2.20-beta | Shorten only the light probe before ingestion. |
| 17 | `cbbgAll` | off | CBBG 1.5.0 or 1.5.1, OpenGL | Prepare eligible float variants from the active pipeline cache at the menu. |

## Voxy and CBBG on 26.3

- `performance.voxy` stops the first search once a block or sky light section meets Voxy's
  `LIGHT_AND_DATA` condition. The original follow-up scan, copying, queue and renderer stay intact.
  A changed instruction layout leaves the method untouched.
- Set `performance.cbbgAll=true` and restart to try the full menu pass. It runs independently of
  Sodium terrain preparation. It takes a snapshot of the active cache keys and asks CBBG for the
  float variant of each compiled pipeline with one RGBA8_UNORM colour target. Only CBBG manages
  the new entries. The pass requires an enabled 16-bit or 32-bit float target. It skips in-world
  reloads, shader packs, Improved Transparency and unknown configurations. The CBBG float warm-up
  system property can also disable it. See `CBBG preload` in the log for counts and duration.
  Reloading resources in a world resets the pipeline cache, whether you press F3+T or change
  resource packs. The menu pass skips these reloads, so CBBG may compile float variants again
  on first use.
- The full pass trades menu time and cache space for fewer first-use compilations. Leave it off
  until appearance, memory use and reloads have been checked. Check 16-bit and 32-bit modes,
  disabled CBBG, the first flight and a second load with another resource pack.
- Older Frame Trials Extra jars containing `VoxelIngestMixin` own both trials. These two patches
  stand down together for those jars. The original Frame Trials still disables the entire module.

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

CBBG 1.5.1 has the same lookup under another class name (`render.f`, in 1.5.0 `render.e`). `CbbgLookup` holds the name
and checksums for each supported version. The trail warm-up checks the same classes before requesting float variants,
independently of Sodium and the terrain and menu settings. CBBG 1.5.1 has no 32-bit mode. Its own preload exists only for
26.4. Checked against the published file's bytecode on 1 January 2027, not tried in the game.

Skipped, as on 26.4.1: with a shader pack on, with Improved Transparency on, and on a backend other than Vulkan or
OpenGL.

## Air haze on 26.3

Corrected on 27 December (evening); the first version of this page said the haze was an ordinary particle layer.

- Atmospherics 2.6.9 for 26.3 draws its haze as particles of `AmbientMistParticle`. When that class loads, it builds a
  pipeline `atmospherics:pipeline/ambient_mist_additive_translucent` (additive blending, its own fragment shader
  `atmospherics:core/particle_no_cutoff`) and registers it with the game's pipeline list by reflection; if that fails,
  the particles use the game's translucent layer.
- With AsyncParticles' GPU particles (on in the 26.3 pack; Atmospherics is in its Creative edition), the draw does not
  bind that object. `GpuParticlePipelines.draw` takes the layer's pipeline and asks `GpuParticlePipelines.of` for a
  copy with AsyncParticles' own vertex format, kept in a map of its own. The game's pipeline cache goes by the object,
  so the copy is compiled separately, at the first draw that uses it.
- The older 26.3.2.4 trial caught a first-flight compilation of the GPU mist variant and its float
  counterpart. The 26.3.5.1-alpha.1 build selects different caches according to Iris support and
  shader state. Do not initialize the mist class or reuse a pipeline from another cache here.
  Trace a first draw and a resource reload on the alpha before proposing a separate warm-up.

## Checks before adding Voxy and the full CBBG pass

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
