# Performance patches for Minecraft 26.4.1

These are client-side ports of gameplay changes exercised in the private Frame Trials series through run 172. The combined source still needs a build and in-game validation. The master switch is on unless the settings file says otherwise (since 27 December 2026; it was off before, while the changes were reviewed). The separate Contrails 1.6.13 compatibility update uses the existing Contrails module settings.

## Activation

Use the 26.4 build of Modpack Patches on Minecraft 26.4.1. The core optimizations are on with matching builds; no file is needed. To change something, merge the desired keys into `config/modpack-patches.properties` with the game closed, preserving unrelated keys. Restart after changes. To switch the module off, set only this key.

```properties
performance.enabled=false
```

The new performance mixins stay off when Fabric sees `vf_frame_trials`, even if the master switch is on. This prevents double application during a transition. Existing Modpack Patches features remain available. Disable the standalone Frame Trials JAR in the test instance before validating this port. Keep any ETF trial configuration used by a separate local ETF build.

Look in the log for `26.4.1 performance mixins selected`, then `Applied performance patch` as targets load. Selection alone does not establish that a transformation succeeded. Unsupported class hashes and unexpected ASM layouts are logged and skipped. A failed required Mixin injection still needs investigation.

## Core optimizations

Each key below starts with `performance.` and defaults to true once the master switch is enabled. Set individual keys to false to isolate a change.

| Key suffix | Scope and behavior |
|---|---|
| `sodium` | On successful explicit free, retire the exact phantom key that Sodium registered for that native buffer. Preserve its leak handling. Also gates the two drain fixes and the Iris guard. |
| `nativeBuffer` | Under `sodium`: gates only the native buffer change, after the same checks. Disable this key to isolate the buffer change. In all six files. |
| `readiness` | Short-circuit Sodium's block and light readiness scan when the result cannot change. Retain the original ready and unready branches. |
| `touch` | Store the entity on its own living render state for Touch ’n Motion. A shallow copy fails the identity check. Non-state callers use the original map. |
| `skylight` | Skip known clear air-to-air edge tests during client chunk packet initialization. Keep the original occlusion test otherwise. |
| `cameraSections` | Move only entering edges of the camera dirty-section grid for one-section moves. Use Minecraft's full walk for initialization, jumps and unsupported layouts. |
| `bbeSlots` | Scan the three shelf or four campfire item slots by index for known lists. Retain the iterator fallback and BBE's dispatcher. |
| `campfireSmokeLightFilter` | Skip the LambDynamicLights dispatch for live, exact-class vanilla campfire smoke. Preserve death cleanup, subclasses and other particles. Disable for packs that give vanilla smoke a light source. |
| `sodiumDrainNotify` | Suppress only the duplicate notification in the outer drain loop. The transfer still notifies the owner. |
| `sodiumDrainBudget` | Charge copied elements times stride as bytes and deduct all merged copy commands. An aborted or empty move spends no copy budget. |
| `irisBatchGuard` | Skip a redundant Iris draw-batch clear only within one render-thread directional move, with the same region, view and clean batch maps. Retain the vertex update, barriers, nested-operation fallback and regular/shadow separation. |
| `skyFadePipelines` | Ask Presentation Tweaks for its six Sodium Sky Fade variants when improved fog and Sky Fade are active and no overlap is detected. |
| `airHazePipeline` | Prepare the Atmospherics air haze pipeline outside worlds if enabled and its shader is present. |
| `fxaaPreload` | Prepare the active Presentation Tweaks FXAA post chain outside worlds. Skip altered resources, cached chains and recovery. |
| `terrainPipelines` | Prepare Sodium terrain with both mask settings. Presentation Tweaks also prepares the marked solid and cutout pipelines when bloom is active. The combined fade and bloom variants require both terrain and fade preparation. |
| `flightClasses` | Resolve up to nine classes without initialization at the first resource load. Skip unavailable classes and unsupported Contrails versions. |
| `lightCopyPages` | Reuse unchanged pages of client block and sky light storage on 26.4.1. |

The simplified Iris guard requires the Sodium group and matching Sodium and Iris classes. It works with either or both drain fixes disabled. Set `performance.irisBatchGuard=false` and restart to disable only the guard.

These are separate from pre-existing patches such as the Touch ’n Motion camera fix and LambDynamicLights first-person option. Sodium readiness has its own independent switch.

## Client light storage

`performance.lightCopyPages=true` is the default. Only client render-thread publication uses paged
snapshots. The updating map stays writable. Set, copy and removal operations record dirty section
keys. A new snapshot shares untouched pages and clones a changed page before its first edit.
The separate sky column index still uses the original clone. Server storage keeps the vanilla path.

Use `performance.lightCopyPages=verify` for a correctness check. It compares every key and layer
identity and publishes the vanilla copy. Exclude these runs from timing comparisons. An unsupported
map, an unexpected writer, a missed clone hook or a detected mismatch disables paging for that
storage. Set the key to `false` to disable all three mixins. Restart after changing it.

Test both light layers across chunk unloads, lighting changes, respawns and dimension switches.
Look for `Light pages BLOCK mode=active` and `Light pages SKY mode=active` in the log, or
`mode=verify` during verification. Use a dimension with skylight to check both layers.
If a layer has no snapshot entry, its activation is unconfirmed. A missing or ambiguous
copy call can leave vanilla copying in place without a warning. Check for later
`disabled for this storage` warnings even after a successful first snapshot.

A Frame Trials Extra jar with its own `LightCloneMixin` takes priority.
The newer timing-only hooks can run alongside the production implementation.

## Preloads

The optional Fabric entrypoint hiveko:preload_policy_v1 is a Predicate of the feature name.
It keeps the existing performance.enabled, performance.touch, performance.fxaaPreload and
performance.skyFadePipelines choices and excludes Frame Trials. The separate flight.preload
groups emf and motion still control the pose and mount classes. Each new owner skips only its
own old fallback. The other flight groups and shader-pack particle rules are unchanged.

These five switches work independently. Presentation Tweaks with its own FXAA or Sky Fade preload
handles that switch directly. The old guarded copies only cover previous jars. With all local work
off, Patches omits its resource-load callback. The updated CBBG port supplies the dynamic float
lookup. The official CBBG 1.5.1 has none, so Patches looks up the 16-bit pipelines through the game's own
layouts, also for Presentation Tweaks. That covers its Horizon fade, its bloom on terrain and its sun and moon glow,
but only while Patches has verified terrain, Sky Fade or haze work of its own. Without a recognised Sodium or
Atmospherics, the sun and moon glow is compiled at its first draw. Bloom's own post passes do not use this path. Older CBBG versions still need the exact checks below. The existing `flight.preload`, `flight.etf_directories` and Elytra Contrails warm-ups retain their own settings.

Pipeline preparation by Patches requires Vulkan or OpenGL, Improved Transparency off and no active Iris shader pack. Presentation Tweaks has its own conditions and also prepares bloom with Improved Transparency on. Unknown render state skips pipeline work. Terrain and Sky Fade require Sodium 0.9.4+mc26.4. Both can run independently. Sky Fade uses the underlying Sodium descriptors even if base terrain preparation is off. The fallback paths target Presentation Tweaks 1.0.0+mc26.4. Air haze targets Atmospherics 2.6.9. It is prepared only when resources load outside a world, with its setting on and its shader present. With enabled CBBG 1.5.1, or verified, enabled CBBG 1.5.0+mc26.4-fabric and a float target, only the requested terrain, Sky Fade and haze variants get a float lookup, each after its base lookup succeeded. The base lookups also work without CBBG.

These preloads can add startup or resource reload time. Check the log for `Flight preload resolved`, `Warm FXAA`, `Warm air haze`, `Warm terrain` and `Warm Sky Fade` where applicable. Verification of a cached result requires observing subsequent use.

## Version and ownership boundaries

The 26.4 client config extends the existing plugin for this package only. The new plugin checks exact installed versions and class digests before touching supported code. Sodium 0.9.4+mc26.4 is a compile-only dependency. The guard targets Iris 1.12.5+mc26.4.1. The smoke filter requires LambDynamicLights 4.14.1+26.4 and the audited AsyncParticles 26.4.5.1 alpha.1 or alpha.2 tick class. The remaining cross-mod hooks have their own pins for BBE 1.5.1 or 1.5.2 and Touch ’n Motion 1.0.5.

No Apple-specific reserves, memory sensors, telemetry, particle scheduling changes, wing-tip diagnostics, registry experiment, duplicate pose bypass or disabled Voxy and sorting trials are included. ETF rule and NBT changes, the EMF arm correction and resource pack model overlays remain separate. The repository's removal of the obsolete AsyncParticles GPU format workaround is preserved.

The 26.4.1 module leaves the full CBBG cache scan, extra city classes, ETF directory lookups and terrain placement and retirement policies outside the core. The direct air haze lookup uses a different object from AsyncParticles GPU mist. The 26.4.5.1-alpha.2 draw path also uses the active subpass. Check the actual cache and subpass on first draw before adding any GPU mist preload.
