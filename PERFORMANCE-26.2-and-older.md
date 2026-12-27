# Performance patches for Minecraft 26.2, 26.1.2, 1.21.11 and 1.21.1

Those changes of the [26.4.1 performance module](PERFORMANCE-26.4.1.md) whose hooked code is the same in the older
packs' mods, each bound to that pack's mod versions and class files (27 December 2026). Read and checked against each
pack's files; **not tried in the game**. The 26.3 file has its own page: [PERFORMANCE-26.3.md](PERFORMANCE-26.3.md).

Same settings as everywhere: `performance.enabled=false` in `config/modpack-patches.properties` switches all of it off,
`performance.<key>=false` one change. Each change applies only to the exact class files it was made for and says so in
the log otherwise. Off while `vf_frame_trials` is installed.

In the log: `<version> performance mixins selected [...]`, then `Applied performance patch` as the classes load.

## What each file has

| # | Key | 26.2 | 26.1.2 | 1.21.11 | 1.21.1 |
|---|---|---|---|---|---|
| 1 | `sodium` | on | on | on | on |
| 2 | `readiness` | on | on | on | on |
| 3 | `touch` | on | on | on | no |
| 4 | `skylight` | on, idle beside ScalableLux | on, idle beside ScalableLux | no | no |
| 5 | `cameraSections` | on | no | no | no |
| 6 | `bbeSlots` | on | no | no | no |
| 7 | `campfireSmokeLightFilter` | on | on | no | no |
| 8, 9 | `sodiumDrainNotify`, `sodiumDrainBudget` | no | no | no | no |
| 10 | `irisBatchGuard` | no | no | no | no |
| 11 to 14 | the pipeline and FXAA preloads | no | no | no | no |
| 15 | `flightClasses` | on (8 names) | on (7 names) | no | no |
| | mixins in the file | 12 | 8 | 4 | 2 |

Bound to:

- **26.2:** Sodium 0.9.1+mc26.2, Better Block Entities 1.4.0+mc26.2, LambDynamicLights 4.12.5+26.2, Touch'n Motion 1.0.5,
  AsyncParticles 26.2.5.1-alpha.1, Minecraft 26.2.
- **26.1.2:** Sodium 0.9.1+mc26.1.2, LambDynamicLights 4.11.3+26.1.2, Touch'n Motion 1.0.5, AsyncParticles
  26.1.5.1-alpha.1, Minecraft 26.1.2.
- **1.21.11:** Sodium 0.8.12+mc1.21.11, Touch'n Motion 1.0.5.
- **1.21.1:** Sodium 0.8.13+mc1.21.1.

## Why the rows are what they are

1. `NativeBuffer.free()` and its constructor have the same code in all these Sodium versions (0.9.1 and 0.8.12 only
   count allocated bytes in a plain field).
2. `ChunkTracker.updateMerged` has the same instructions; in 0.8.x one called method has another name, which the
   rewrite does not look at. The rewritten method is the same listing in all four.
3. Touch'n Motion 1.0.5 keeps the entity per render state in the same way from 1.21.11 on, and the game makes a new
   render state for every entity on every frame in all of them. On 1.21.11 the two hooks name `filled` and `of` without
   their parameter types, because that file names the game's classes by their run-time names. 1.21.1 has no render
   states.
4. `ChunkSkyLightSources` is the same class in 26.1.2 and 26.2; the chunk packet method has another signature there,
   which the hook names. **In these two packs ScalableLux replaces the light engine**: it leaves a chunk's sky light
   sources empty and skips the scan this change shortens, so the change finds nothing to do and the game's own call runs.
   It does its work only without ScalableLux. 1.21.x: the edge test differs and ScalableLux is in those packs too, so
   nothing was written for them.
5. `SectionUpdateTracker` and `RotatingSectionStorage` are the same classes in 26.2. They do not exist before 26.2.
6. Better Block Entities 1.4.0 has the same shelf and campfire managers. 1.3.x has none.
7. LambDynamicLights 4.12.5 and 4.11.3 have the same particle tick and the same `canLightParticle`; AsyncParticles'
   tick class has the same code. LambDynamicLights for 1.21.x has no particle lights.
8. to 10. Sodium before 0.9.3 has no buffer arena, so the drain method and the defragment step do not exist.
11. to 14. Not ported. These game versions have no `RenderSystem.getCompiledPipelineNullable` and another post chain
    cache (`ShaderManager$CompilationCache`; 1.21.1 has no shader manager class). Preparing pipelines there would be
    new code against another interface, with CBBG's part to work out again for each version. Atmospherics 2.6.6 has no
    air haze renderer.
15. The class list, with the names that exist in each version. On 1.21.x the game's classes have other names when the
    game runs; the older `flight.preload` warm-up, which every version has, covers flights there.

## What was checked

- Every checksum against the pack's own files (26.2: 28, 26.1.2: 19, 1.21.11: 6, 1.21.1: 4). The game's classes were
  taken from Mojang's client jars, not from a build tool's merged copy. 1.21.x pins no game class.
- The mixins against the game and all jars of each pack: no finding in 26.2, 26.1.2 and 1.21.1. On 1.21.11 the check
  could only be run on classes that still have the game's readable names (the release build renames them), so
  `LivingStateMixin`'s target is confirmed only by name.
- The readiness rewrite on the real `ChunkTracker` of all four packs, and the slot scan rewrite on Better Block
  Entities 1.4.0: rewritten, a second run refuses, ASM's verifier passes.
- Other mods on the hooked classes: Fancy World Animations and ModernFix add code at the end of the chunk packet method,
  ScalableLux as described, Tweakeroo hooks other methods of `SectionUpdateTracker`, Not Enough Animations and Horseman
  have mixins on the render state that inject into no method. None redirects a hooked call.
