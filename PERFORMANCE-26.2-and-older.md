# Performance patches for Minecraft 26.2, 26.1.2, 1.21.11 and 1.21.1

Those changes of the [26.4.1 performance module](PERFORMANCE-26.4.1.md) whose hooked code is the same in the older
packs' mods, each bound to that pack's mod versions and class files (27 December 2026), and two preload pilots for
26.2 that are off by default. Read and checked against each pack's files; **not tried in the game**. The 26.3 file has its own page: [PERFORMANCE-26.3.md](PERFORMANCE-26.3.md).

Same settings as everywhere: `performance.enabled=false` in `config/modpack-patches.properties` switches all of it off,
`performance.<key>=false` one change. Each change applies only to the exact class files it was made for and says so in
the log otherwise. Off while `vf_frame_trials` is installed.

In the log: `<version> performance mixins selected [...]`, then `Applied performance patch` as the classes load.

## What each file has

| # | Key | 26.2 | 26.1.2 | 1.21.11 | 1.21.1 |
|---|---|---|---|---|---|
| 1 | `sodium`, and under it `nativeBuffer` | on | on | on | on |
| 2 | `readiness` | on | on | on | on |
| 3 | `touch` | on | on | on | no |
| 4 | `skylight` | on, left out beside ScalableLux | on, left out beside ScalableLux | no | no |
| 5 | `cameraSections` | on | no | no | no |
| 6 | `bbeSlots` | on | no | no | no |
| 7 | `campfireSmokeLightFilter` | on | on | no | no |
| 8, 9 | `sodiumDrainNotify`, `sodiumDrainBudget` | no | no | no | no |
| 10 | `irisBatchGuard` | no | no | no | no |
| 11, 12 | `skyFadePipelines`, `airHazePipeline` | no | no | no | no |
| 13 | `fxaaPreload` | pilot, off by default | no | no | no |
| 14 | `terrainPipelines` | pilot, off by default | no | no | no |
| 15 | `flightClasses` | on (8 names) | on (7 names) | no | no |
| | mixins in the file | 12 | 8 | 4 | 2 |

Bound to:

- **26.2:** Sodium 0.9.1+mc26.2, Better Block Entities 1.4.0+mc26.2, LambDynamicLights 4.12.5+26.2, Touch'n Motion 1.0.5,
  AsyncParticles 26.2.5.1-alpha.1, Minecraft 26.2. The two pilots also: Presentation Tweaks 1.0.0+mc26.2, and when
  installed Iris 1.11.2+mc26.2 and CBBG 1.5.0+mc26.2 or 1.5.1+mc26.2.
- **26.1.2:** Sodium 0.9.1+mc26.1.2, LambDynamicLights 4.11.3+26.1.2, Touch'n Motion 1.0.5, AsyncParticles
  26.1.5.1-alpha.1, Minecraft 26.1.2.
- **1.21.11:** Sodium 0.8.12+mc1.21.11, Touch'n Motion 1.0.5.
- **1.21.1:** Sodium 0.8.13+mc1.21.1.

## Why the rows are what they are

1. `NativeBuffer.free()` and its constructor have the same code in all these Sodium versions (0.9.1 and 0.8.12 only
   count allocated bytes in a plain field). In these four files `sodium` gates only this change, so
   `performance.nativeBuffer=false` does the same as `performance.sodium=false`; the key exists so that one line works
   in every version.
2. `ChunkTracker.updateMerged` has the same instructions; in 0.8.x one called method has another name, which the
   rewrite does not look at. The rewritten method is the same listing in all four.
3. Touch'n Motion 1.0.5 keeps the entity per render state in the same way from 1.21.11 on, and the game makes a new
   render state for every entity on every frame in all of them. On 1.21.11 the two hooks name `filled` and `of` without
   their parameter types, because that file names the game's classes by their run-time names. 1.21.1 has no render
   states.
4. `ChunkSkyLightSources` is the same class in 26.1.2 and 26.2; the chunk packet method has another signature there,
   which the hook names. **In these two packs ScalableLux replaces the light engine**: it leaves a chunk's sky light
   sources empty and skips the scan this change shortens. Beside it the two hooks would only sit on the same methods as
   ScalableLux's own and do nothing, so they are left out while the mod `scalablelux` is installed (the log says so).
   Without ScalableLux they are applied as before. 1.21.x: the edge test differs and ScalableLux is in those packs
   too, so nothing was written for them.
5. `SectionUpdateTracker` and `RotatingSectionStorage` are the same classes in 26.2. They do not exist before 26.2.
6. Better Block Entities 1.4.0 has the same shelf and campfire managers. 1.3.x has none.
7. LambDynamicLights 4.12.5 and 4.11.3 have the same particle tick and the same `canLightParticle`; AsyncParticles'
   tick class has the same code. LambDynamicLights for 1.21.x has no particle lights.
8. to 10. Sodium before 0.9.3 has no buffer arena, so the drain method and the defragment step do not exist.
11. and 12. Not ported. Sky Fade has no pipelines of its own before 26.4 (it is part of the terrain shader), and
    Atmospherics 2.6.6 has no air haze renderer.
13. and 14. **26.2: two pilots, see below.** 26.1.2 and 1.21.x: not ported. Their Sodium keeps its terrain shaders as
    OpenGL programs that belong to one renderer and are deleted with it, so a renderer made only for a warm-up cannot
    fill the real one's cache. Their post chain loader does not compile the pipeline when it loads a chain, so loading
    FXAA early would leave the shader compile where it is, at the first draw. 1.21.1 has no shader manager class.
15. The class list, with the names that exist in each version. On 1.21.x the game's classes have other names when the
    game runs; the older `flight.preload` warm-up, which every version has, covers flights there.

## The two pilots on 26.2

Both are **off unless switched on**: `performance.terrainPipelines=true` and `performance.fxaaPreload=true` in
`config/modpack-patches.properties`. Each has its own switch and its own file checks, and neither depends on the
other or on `flightClasses`. They exist to be measured; nothing says yet that they save a hitch.

How 26.2 differs from 26.3: the game has no `RenderSystem.getCompiledPipelineNullable`. A draw compiles a pipeline
through the device's own cache (`getOrCompilePipeline`), and `GpuDevice.precompilePipeline` fills that same cache, on
Vulkan and on OpenGL. The cache goes by the pipeline object, so a warm-up helps only if it hands over the very object
a pass will bind.

**Terrain** (`SodiumWarmup`, `ResourcePreload.warm`), after every resource load:

- Sodium 0.9.1 builds a pass's pipeline in `ShaderChunkRenderer.compileProgram` on first use and keeps it in a static
  map that every renderer shares; `begin` reads that map. The preload asks that method for the solid, cutout and
  translucent pass through a renderer that is never drawn with. Its constructor only stores the vertex type and
  format, so nothing is made on the graphics card. A world's renderer then finds the same three objects.
- Presentation Tweaks' Sky Fade is part of these pipelines on 26.2: it rewrites the terrain fragment shader as the
  game hands it out and widens Sodium's bind group when the class loads, both without looking at a setting.
- Iris 1.11.2 makes `createShader` read the compact vertex format whatever the renderer's own is, so the map never
  holds a pipeline for another format. Under a shader pack nothing is warmed.
- CBBG for 26.2 (1.5.0, and 1.5.1 with the same swap classes) swaps the pipeline when a pass binds it
  (`RenderPassMixin`, at the head of `setPipeline`), on Vulkan only. So on Vulkan the preload asks CBBG's own method for the object it would swap in, with the one colour
  attachment Sodium's pass has (the main target), and compiles that one; the 8-bit one is left alone. On OpenGL, and
  without CBBG, it compiles Sodium's own. With a CBBG file that was not read, nothing is warmed on Vulkan.
- Skipped with Improved Transparency (the translucent pass then draws into another target) and on any other backend.

**FXAA** (`FxaaWarmup`), at the menu only, when Presentation Tweaks' FXAA is on:

- 26.2 keeps post chains in `ShaderManager.compilationCache`. The preload calls the cache's own loader
  (`getOrLoadPostChain`), which stores a chain only after it loaded; the public wrapper is avoided because it stores
  failures and starts the game's resource recovery. On 26.2 loading a chain compiles each pass's pipeline
  (`PostChain.createPass` calls `precompilePipeline` and refuses an invalid one).
- The pass writes Presentation Tweaks' own 8-bit result target, which CBBG does not turn into a float target, so there
  is no second variant of this pipeline.
- It runs only if the effect file, the fragment shader and the game's `core/screenquad` vertex shader are the files
  that were read (three checksums), so a resource pack that replaces one of them switches it off.

In the log: `Warm terrain id=... key=... bound=... boundKey=... target=... valid=... us=...` once per pass, and
`Warm FXAA loaded=... chain=... us=...`. `key` and `boundKey` are the objects' identity numbers, to compare with what a
world binds. A line in the log shows that the call ran, not that a compile was saved.

What to measure before either is switched on for everyone: cold starts with neither, terrain only, FXAA only and both,
in both orders; time to the menu, the first world frame, the first terrain and FXAA binds and whether they compile
again; a resource reload; Vulkan and OpenGL; CBBG on and off; shader pack on and off.

## What was checked

- Every checksum against the pack's own files (26.2: 64 class files and 3 resources, 26.1.2: 19, 1.21.11: 6,
  1.21.1: 4). The game's classes were taken from Mojang's client jars, not from a build tool's merged copy. 1.21.x pins
  no game class.
- For the pilots, read in the 26.2 pack's files: the device's `precompilePipeline` and `getOrCompilePipeline` on both
  backends, Sodium's `compileProgram`, `createShader`, `begin` and the render pass it opens, CBBG's `RenderPassMixin`
  and its pipeline swap, Iris' hooks on Sodium's shader renderer, Presentation Tweaks' two terrain hooks, the post
  chain cache, its loader and `PostChain.createPass`, and which targets CBBG makes float. Every method the preload
  calls by name exists in those files.
- The mixins against the game and all jars of each pack: no finding in 26.2, 26.1.2 and 1.21.1. On 1.21.11 the check
  could only be run on classes that still have the game's readable names (the release build renames them), so
  `LivingStateMixin`'s target is confirmed only by name.
- The readiness rewrite on the real `ChunkTracker` of all four packs, and the slot scan rewrite on Better Block
  Entities 1.4.0: rewritten, a second run refuses, ASM's verifier passes.
- Other mods on the hooked classes: Fancy World Animations and ModernFix add code at the end of the chunk packet method,
  ScalableLux as described, Tweakeroo hooks other methods of `SectionUpdateTracker`, Not Enough Animations and Horseman
  have mixins on the render state that inject into no method. None redirects a hooked call.
