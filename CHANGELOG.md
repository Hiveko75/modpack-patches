# Changelog

## 1.1.0

- **No old sky under water on 26.4** (2 Jan 2027, not tried in the game). With Iris 1.12.5, Improved Fog on and no shader
  pack, a grey, orange or starry black strip could show under water where no terrain hides the sky. The sky is
  now filled with the colour of the water fog first. The fix goes by Iris' version number and is on only for 1.12.5.

- **Extreme Sound Muffler 4.09 on 26.4** (2 Jan 2027, not tried in the game). Sounds that only a resource pack adds also
  appear in the All list with version 4.09. They still do with 4.07 and 4.08.

- **CBBG 1.5.1 on 26.3 and 26.2** (1 Jan 2027, not tried in the game). Modpack Patches now also works with CBBG 1.5.1 on
  these versions. On 26.3 it can prepare the 16-bit shaders for terrain and Elytra Contrails while resources load, as it
  did with 1.5.0. On 26.2 this applies to the optional `performance.terrainPipelines` setting, which is off by default.
  CBBG 1.5.0 still works. On 26.3, the optional float warm-up for trails now checks the CBBG classes as well as
  the version. An unrecognized file leaves the regular trail warm-up available.

- **Official CBBG 1.5.1 on 26.4.1** (1 Jan 2027, not tried in the game). Modpack Patches can prepare 16-bit shaders
  while resources load with this version too: for terrain, Horizon fade, the glow of lights, sun and moon, and, when the game
  starts, air haze. Each is prepared only if its setting is on and the installed mods are versions Modpack Patches
  knows. CBBG's own "Preload pipelines" setting, off by default, covers shaders the game itself has loaded.

- **Saving settings** (30 Dec, not tried in the game). Settings are written to a temporary file before replacing the
  original. If the light switch fails, Modpack Patches checks whether first-person light is still
  off before keeping the restore flag. If clearing that flag fails, it retries while the game runs.

- **First-person light and Better Clouds** (30 Dec, not tried in the game). If Modpack Patches cannot save the setting it needs to restore
  first-person light, it leaves the light on and pauses automatic switching until restart.
  The Better Clouds toggle now shows its failure message if a required class cannot link.

- **Elytra Contrails 1.6.13** (30 Dec, not tried in the game). Elytra Contrails 1.6.13 now uses the existing trail patches on Minecraft
  26.4 and 26.4.1. The optional player trials remain off by default.
  The wing trial skips reuse when it cannot inspect attachment tables. Shader particle filtering on 26.x
  now uses the same particle type for the registry lookup and the cache.

- **Better Block Entities 1.5.2** (30 Dec). The faster shelf and campfire slot scans also run with Better Block
  Entities 1.5.2 on 26.3 and 26.4.1. They stay on with 1.5.1. The two classes they change are the same in both.

- **Contrails trials and Voxy** (30 Dec, not tried in the game). The optional Contrails settings and emitter trials release cached
  data on reload, including on idle workers. Diagnostic counts stay together during reporting. Voxy now
  checks the graphics API and reads its name from the same device selection.

- **Fixes after a code review** (30 Dec, not tried in the game). Mist list operations on 26.4.1 release their lock on failure.
  Extreme Sound Muffler picks up pack swaps with the same number of sounds. Particle filters keep each shader
  pack's cache separate. Voxy keeps a copy of the requested uniforms. Long dotted version numbers are read
  without recursion.

- **Three performance changes** (28 Dec, evening; the 1.1.0 files were replaced; reviewed by reading, not tried in the
  game).
  - 26.3 can stop Voxy's initial light search as soon as it finds a qualifying section.
  - 26.3 can prepare additional CBBG float pipelines at the menu with `performance.cbbgAll=true`.
    This optional pass can increase loading time and cache size.
  - 26.4.1 reuses unchanged pages when publishing client light data. Set `performance.lightCopyPages=false`
    to use vanilla copies or `verify` to compare both paths while keeping the vanilla result.
- **Performance module, after Codex's review of the ports** (27 Dec, evening; read and checked against the packs'
  files, not tried in the game).
  - `performance.nativeBuffer` (all six files, on by default): a switch of its own under `performance.sodium` for the
    native buffer change, so that change can be compared alone. Off, 17 of the 18 mixins of 26.3 and 26.4 stay.
  - 26.2: two preload pilots, **off unless switched on**. `performance.terrainPipelines=true` compiles Sodium's three
    terrain pipelines after a resource load, through the device's `precompilePipeline`; on Vulkan with CBBG it compiles
    the float variant CBBG would swap in, and only that one. `performance.fxaaPreload=true` loads Presentation Tweaks'
    FXAA post chain at the menu, which on 26.2 also compiles its pipeline. Both are bound to the 26.2 pack's exact
    files and are there to be measured.
  - 26.2 and 26.1.2: the two sky light hooks are left out while ScalableLux is installed, where they had nothing to do.
  - 26.3: the page said Atmospherics' haze was an ordinary particle layer. It has a pipeline of its own, and
    AsyncParticles' GPU route compiles a separate copy of it. Corrected; no preload was added, a trace comes first.
  - 26.1.2 and 1.21.x get no terrain or FXAA preload: their Sodium keeps terrain shaders per renderer, and their post
    chain loader does not compile the pipeline.
  Pages: [26.2 and older](PERFORMANCE-26.2-and-older.md), [26.3](PERFORMANCE-26.3.md).
- **Performance changes for 26.2, 26.1.2, 1.21.11 and 1.21.1** (27 Dec, afternoon; read and checked against each
  pack's files, not tried in the game). Each file gets those changes of the 26.4.1 module whose hooked code is the same
  in that pack's mods: Sodium's native buffer cleanup and chunk readiness shortcut in all four; Touch'n Motion's
  render-state lookup from 1.21.11 on; the campfire smoke filter and the class preload in 26.2 and 26.1.2; the camera
  section grid and the Better Block Entities slot scans in 26.2. The packet skylight change is in 26.2 and 26.1.2 too,
  but beside ScalableLux, which those packs have, it finds nothing to do. Not in these files: the two drain fixes and
  the Iris guard (Sodium before 0.9.3 has no buffer arena) and the pipeline and FXAA preloads (the older game versions
  compile pipelines another way; that would be new code). Same switches. The table is in
  [PERFORMANCE-26.2-and-older.md](PERFORMANCE-26.2-and-older.md).
- **Performance module for 26.3** (27 Dec, afternoon; read and checked against the 26.3 pack's files, not tried in the
  game). The 26.3 file has the changes of the 26.4.1 module, each bound to the mod versions and class files of the 26.3
  pack (Sodium 0.9.3-beta.1, Iris 1.11.7, Better Block Entities 1.5.1, LambDynamicLights 4.13.1, Touch'n Motion 1.0.5,
  AsyncParticles 26.3.5.1-alpha.1, Presentation Tweaks 1.0.0, CBBG 1.5.0). The nine hooks, the two drain fixes and the
  Iris guard are the same code, because the classes they change are the same or differ elsewhere. Of the five preloads
  the class preload and the FXAA preload are the same; the terrain preload is written anew for Sodium 0.9.3, which
  builds its pipelines inside the chunk renderer; Sky Fade needs none on 26.3, where it is part of the terrain shader;
  the air haze preload is left out, because Atmospherics for 26.3 has no air haze renderer. Same switches as on 26.4.1.
  The table is in [PERFORMANCE-26.3.md](PERFORMANCE-26.3.md).
- **Shader particle lists work for Atmosphere Tweaks** (26.1.2 to 26.4; 27 Dec, not tried in the game). The mod draws
  its haze and rain rings itself, so the lists found nothing to leave out once it replaced the resource pack. It now
  asks this module on every tick, with the resource pack's particle names. Its 26.x files draw after the shader
  pack's last pass, so the lists 26.3 had are the default everywhere: the Nether haze only with Mellow, the End haze
  not with Eclipse and Bliss, the Overworld haze with every shader pack, no rain rings with Eclipse, Bliss and plain
  Complementary Unbound. The settings are unchanged. Needs the Atmosphere Tweaks file of 27 December (second build).
- **Flight warm-up on** (27 Dec, not tried in the game): `flight.preload` loads all its class groups before a world
  opens unless the settings file says otherwise; `flight.preload=none` switches it off. Until now it was off unless
  set. What it adds to the start-up time has not been measured; the log line "Flight preload ... resolved" gives it.
  `flight.etf_directories` stays off.
- **"Next music track" key moved to Convenience Tweaks** (27 Dec). It is no longer in this mod; in the Vanilla Finest
  packs it never ran, because they have Simple Music Control.
- **Performance module (26.4.1).** Fifteen changes that save work in Sodium, Iris, Better
  Block Entities, LambDynamicLights, Touch'n Motion and the game itself: nine hooks, a guard for Iris' draw batches and
  five preloads. They are on; `performance.enabled=false` in `config/modpack-patches.properties` switches all of them
  off. Each has a switch of its own, and each applies only to the exact class files it was made for, so with another
  mod version it stays off and says so in the log. The list and the switches are in [PERFORMANCE-26.4.1.md](PERFORMANCE-26.4.1.md).
  The Sky Fade and FXAA preloads are tied to the Presentation Tweaks 1.0.0 file of 27 Dec. (27 Dec; read and checked
  against the 26.4 pack's files, not tried in the game in this build.)
- **Elytra Contrails 1.6.12 (26.4 and 26.3) and 1.6.91 (26.2).** The Contrails modules accept the new versions. Their
  hooks were compared with the new files: every one finds its place. In 1.6.91 one calculation in the trail manager
  changed and the trail system got a thread check; the hooks around them are untouched. (27 Dec, not tried in the game.)
- **Warm-up lists for the mod versions the packs have now** (`flight.preload`): AsyncParticles 26.4.5.1,
  26.3.5.1, 26.2.5.1 and 26.1.5.1, Entity Model Features 3.3.16, Entity Texture Features 7.2.11, Fancy World Animations
  1.3.19 and 1.3.15, EMF Compat: Core 2.4.0 and Presence Footsteps 1.12.4 on 1.21.11. Every class these lists name exists
  in those versions. (27 Dec.)

- **Atmospherics (26.3).** The AirHaze crash fix now prepares its shader in memory from Minecraft's
  own files. The mod no longer bundles a copy of the shader.

- **AsyncParticles module removed (26.4).** It was made for AsyncParticles 26.4.2.0, whose GPU drawing stopped the
  game with Iris 1.12.5 shader packs ("Invalid vertex format"). AsyncParticles 26.4.5.1-alpha.1, which the 26.4 pack
  has now, accepts Iris 1.12.5's particle format itself and passes on the particle ids, so the module is gone. The
  Atmospherics mist lock stays. (25 Dec; the new AsyncParticles was read, not tried in the game.)
- **New name: Modpack Patches** (was Vanilla Finest Fixes). The mod id is now `modpack-patches`, and the settings are in
  `config/modpack-patches.properties`. The old settings are taken over on the first start. Only a key set
  for "Next music track" has to be set again. When the old jar is still in the mods folder, only the new one is loaded.
  (24 Dec.)
- **No more black Better Clouds without a shader pack (26.4 and 26.3).** Better Clouds 1.15 and 1.16 sort their preset
  list when resources load and keep only the selected position, so "Mellow (auto)" could take the place of "Default".
  Its gamma is made for Mellow and turns the clouds almost black without it. The module now notices the sorting and
  selects the right preset again. (23 Dec, not tried in the game yet.)
- **Skyboxify module removed (26.3).** It was made for Skyboxify 3.4. Skyboxify 3.6, which the packs have now, asks for
  its pipeline at drawing time itself, so shader packs draw its sky layers without help. (23 Dec.)
- **Mod icon of its own:** a plaster on red, in the pixel style of Convenience Tweaks, Presentation Tweaks and Keycaps,
  in place of the modpack's grass block. (22 Dec.)
- **Skin Shuffle previews no longer speed up with the frame rate (26.4, 26.3, 26.2, 26.1.2 and 1.21.11; Skin Shuffle
  2.16, 2.15, 2.11 and 2.10).** The preview player's breathing and arm sway, and the colour change of the "Loading" text, ran about 1.5 times too fast at 60
  frames per second and 6 times at 240. Skin Shuffle advances its preview clock every frame by the game's partial
  tick (how far the current tick has got, 0 to 1) where the time since the last frame was meant. The module gives
  the two places that read that clock a real-time one (`skinshuffle.clock`). Before 2.15 a resource pack's player animation is held still in the preview, so on 26.1.2
  and 1.21.11 it is the game's own arm sway and the "Loading" text that change. (21 Dec, tested by Hiveko on 22 Dec;
  26.1.2 and 1.21.11 added on 22 Dec, not tested in game yet.)
- **Enchanted's Sodium Options 1.4.3 (26.4):** the tooltip module works with the author's own 26.4.1 file, which
  replaces Hiveko's port. Its tooltip method no longer receives the pointer's position; the module reads it from
  Minecraft. (22 Dec; compiled and checked against the file, not tested in game.)
- **CBBG's float pipelines are prepared before the title screen (26.3, Elytra Contrails 1.6.11 with CBBG 1.5.0).**
  CBBG makes a 16-bit copy of a pipeline the first time something is drawn with it, and by Codex's measurements
  several of those fell into a first flight. When a resource load ends, the module now asks CBBG for the copies of
  the trail and of 16 of the game's own pipelines. CBBG itself is not changed. Patch by Codex, checked against the game, CBBG, Iris and
  Elytra Contrails here. (22 Dec; not tested in game.)
  - `elytratrails.pipeline_warm_up` in `config/modpack-patches.properties`: `true` (the default), `trail` (the
    regular trail alone) or `false`.
  - Changed from the patch: a shader pack is recognised by whether Iris has one loaded, not by Iris' "enabled" setting,
    which is on by default without any pack; and a reload inside a world works while the FXAA picture of
    Presentation Tweaks stands in for the main one.
- **Elytra Contrails: its trail pipelines are prepared while resources load (26.4 and 26.4.1, Elytra Contrails
  1.6.11).** Elytra Contrails keeps its four trail styles outside the list the game compiles at load, so the
  first trail of a session waited for a pipeline to compile in the middle of a flight. The module adds the styles
  to that list; the game then compiles them with its own pipelines. Builds of cbbg with the float warm-up
  prepare their 16-bit copies from the same list. Patch by Codex, checked against the game and Elytra Contrails
  1.6.11 here. (21 Dec; not tested in game.)
  - `elytratrails.pipeline_warm_up` in `config/modpack-patches.properties`: `true` (the default) takes the
    styles of your enabled trail profiles, `all` takes all four, `false` switches it off. A change counts from
    the next resource reload.
  - The game treats these pipelines as required. If one fails to compile, the resource load fails; set the
    switch to `false` in that case.
  - The module's compile dependency for 26.4 is now Elytra Contrails 1.6.11 (was 1.6.10).
- **Elytra Contrails: a lighter wing query, and its first run moved to world entry (26.4, 26.3, 26.2, 26.1.2,
  1.21.11).** Three savings, each with its own switch in `config/modpack-patches.properties`. They come from
  test code Hiveko had made and measured on 26.3 (parts 1, 2 and 4 of it); written anew here for every version
  they fit. (21 Dec; compiled for every version, not tested in game.)
  - The mod's private draw of the flying player, which only looks for the elytra model, no longer draws the
    game's armor layer (`elytratrails.wing_query_without_armor`).
  - While your own wings are still unfolding, the mod's "not valid on this frame" answer is given without the
    draw after the mod gave it once in that glide (`elytratrails.unfolding_reuse`; 26.2 to 26.4 only, the older
    Elytra Contrails versions have no such answer).
  - The first, slow wing query of a session runs once when you enter a world wearing or carrying an elytra,
    not on the first frames of the first glide (`elytratrails.world_entry_warm_up`).
  - Not taken from the test code: the search of EMF models for trail emitters (it only runs with EMF 3.3.17
    exactly). The warm-up of render pipelines came separately, see the entry above.
  - Nothing of this on 1.21.1: Elytra Contrails 1.4.7.5 has no wing query.
- **Better Block Entities 1.4.1 and newer can run on Sodium 0.9.3-beta.1 (26.3).** Later builds of Sodium 0.9.3
  renamed five methods that read a quad's corners (`getX`, `getY`, `getZ`, `getTexU`, `getTexV` became
  `sodium$getX` and so on), and Better Block Entities calls the new names. The module gives Sodium 0.9.3-beta.1
  those names; each calls the old method, whose code is the same in 0.9.3-beta.1 and 0.9.4. It stays off when
  Sodium already has the new names. Read from the jars: nothing else in Better Block Entities 1.5.0 needs a newer
  Sodium. The pack also has to lift Better Block Entities' own Sodium requirement
  (`config/fabric_loader_dependencies.json`). (20 Dec; not tested in game.)
- **Not Enough Animations: no powder snow search while gliding (all six versions).** For every player model it
  draws, the mod asked its freezing animation whether it applies, and the answer is a walk over the blocks inside
  the player's box. While gliding, the mod's own elytra animation always wins (priority 3000 against 400, every
  body part), so the question is now answered "no" at once in that pose. Nothing that is drawn changes. Made for
  Not Enough Animations 1.12.8. (20 Dec; not tested in game.)
- **Elytra Contrails: fewer wing queries in first person (26.4, 26.3, 26.2, 26.1.2, 1.21.11).** Elytra Contrails
  builds the flying player's model once more on every frame to find the wing tips, but only "Max Samples Per
  Second" of those results become trail points; the others only move the newest end of the trail to the wing tip.
  In first person that end is hidden by "Fade First Person Trail", so there the query now runs only on the frames
  that record a point: with the packs' settings at 120 fps about 20 times a second, not 120. Third person, other
  players, the sample rate, EMF trail spawners and the checks that end a trail are as before; a trail that has to
  end because its emitters changed ends at most one sample later. It is skipped only while the three newest
  recorded points are younger than the fade time, so nothing is skipped with a fade time too short for the sample
  rate. `elytratrails.first_person_snap_skip=false` in `config/modpack-patches.properties` switches it off, to
  compare. Not on 1.21.1, where Elytra Contrails works in another way. (20 Dec; not tested in game.)
- **Iris and Better Clouds modules work on 26.4 again.** The 26.4 pack has Iris 1.12.5 and Better Clouds
  1.16.0-beta.6, and the modules only accepted Iris 1.11 and Better Clouds 1.15, so on 26.4 they were off: Improved
  Transparency did not come back after shaders were switched off, the shader particle rules did not run (haze and
  rain left out with certain shader packs), and the Better Clouds toggle key and the automatic Mellow cloud preset
  were missing. Both versions are accepted now. Read from the 26.4 jars: Iris 1.12.5 switches Improved Transparency
  off in the same two places, and every setting and method the modules read by name is there. The glint crash fix
  stays for Iris 1.11.7 only. (20 Dec; not tested in game.)
- **Atmospherics mist lock cannot freeze the game (26.4).** The lock is taken when a method starts and let go when it
  returns, so a method that ended with an error kept it, and every other thread would have waited for it for ever.
  A thread now waits at most two seconds; after that the module turns itself off for the session with a warning in
  the log, and the game goes on as it does without the module. No such case was seen. The two methods' parameter is
  a class of Atmospherics that is not public, so they cannot be wrapped in a try/finally from outside. (20 Dec; not
  built yet.)
- **Haze defaults follow whether the Polytone GPU particles module really runs (26.3).** The lists of particles left
  out with a shader pack used the shorter "haze is drawn after the shader pack" defaults whenever the installed
  Polytone was the one that module is made for. If the module was switched off in the settings or had turned itself
  off after a failure, the haze was still spawned and never seen. The defaults now fall back to leaving the haze
  out in that case. (20 Dec.)
- **Haze by shader pack (26.3).** The Nether haze of the Vanilla Finest Atmosphere pack is now shown with Mellow
  and left out with every other shader pack; the End haze is shown with Mellow and Complementary and left out with
  Eclipse and Bliss, which draw their own. Before, the Nether haze was left out with every shader pack and the End
  haze with none. A per-pack rule can now be a plain "not" (`!Mellow=...`). (19 Dec.)
- **Window resize refresh removed (26.3, 26.4).** It worked around the game running slower after a world was loaded
  in a window and fullscreen was entered later. Cubes Without Borders 5.0.1 changes how the window goes to
  borderless fullscreen on Windows, and with it that slowdown no longer happens (tested by Hiveko on 26.3), so the
  packs update it and the module is gone. The `windowResizeRefresh` settings are no longer read. (18 Dec; the
  1.1.0 files were replaced.)
- **Atmospherics air haze crash with AsyncParticles (26.4).** Atmospherics 2.6.9 for 26.4 keeps its mist particles in
  a plain list that the air haze drawing walks every frame. AsyncParticles makes the particles on its own thread, so
  the list could change while it was being walked, and the game crashed (ConcurrentModificationException in
  `extractAirHaze`, 18 Dec). The new module puts one lock around every place that touches the list. Only with
  Atmospherics 2.6.9. (Added on 18 Dec; the 1.1.0 files were replaced.)

- **Languages:** Hungarian and 15 more languages for the Better Clouds toggle, the music key, the chick subtitle and
  the Skin Shuffle key note. (Added on 17 Dec; the 1.1.0 files were replaced.)

- **Skin Shuffle preset keys (26.x):** keys without a default use the game's own "no key" (0 on 26.3 and later; -1,
  used before, made the game crash after "Reset" in the controls). (Added on 17 Dec; the 1.1.0 files were replaced.)
- **Extreme Sound Muffler 4.08 (26.4):** the module that adds resource pack sounds to ESM's All list also runs with
  4.08. Against 4.07 only ESM's inventory button code changed, nothing the module uses. (Added on 17 Dec; the
  1.1.0 files were replaced.)
- **Polytone GPU particles with a shader pack (26.3).** Polytone draws its GPU particles (in the pack: the
  Atmosphere air grains and rain rings) into the main picture right after the game's main pass. With an Iris shader
  pack, Iris' final pass later writes the finished picture over it, so the particles never show. While a shader pack
  is in use, the new module keeps Polytone from adding that pass and runs Polytone's own drawing after Iris' final
  pass instead, with the scene's depth, so blocks still hide the particles. The shader pack does not light them; they
  look as they do without shaders. Any Polytone 26.3 build; `shaders.polytone_gpu_particles_after_final=false` in
  config/modpack-patches.properties switches it off. Seen working in game with Complementary Reimagined (16 Dec,
  AsyncParticles fully on, Polytone's own async particles off).
  The drawing uses the level's own projection, kept from where Polytone would have added its pass (after Iris' final
  pass the hand's projection can still be set). This was tried for the missing dust ahead of a flying player and
  was not the cause (see the player emitters entry); kept because the level's projection is the right one to draw
  with.
- **Polytone player emitters (26.3).** Polytone places an entity emitter in two ways: while the entity's model is
  drawn, the emitter's x/y/z are taken in the model's space (turned with the body and flipped like the model), even
  when the emitter names no bone; when the model is not drawn (the local player in first person), they are world
  directions from the entity. The local player's model is drawn in third person, in an Iris shader pack's shadow
  pass and in the inventory, so the Atmosphere dust that starts upwind and ahead of a moving player went the wrong
  way with shaders or in third person (seen in game in third person without shaders, 16 Dec). For the local player,
  emitters without a bone now always get the world frame Polytone uses without a model. Emitters on a bone and all
  other entities stay as Polytone does them. Cause found in Polytone's code (EntityModifier.gatherParticleSpawns,
  EntityModifiersManager.onTick).
- **Shader particles module: default list by version.** In 26.3, where the Polytone GPU particles module draws them
  after the shader pack, only the Nether haze is left out with a shader pack; the End haze, the Overworld haze and
  the mist stay (seen in game with Complementary Reimagined in the End, 16 Dec). Elsewhere all four GPU hazes are left
  out (`vf_atmosphere:overworld_haze` and `vf_atmosphere:overworld_mist` are new in the list), because there they are
  not seen with a shader pack and only cost frame rate. A list set in the settings file still wins.
- **Shader particles module: rules for one shader pack.** With Eclipse, which draws its own rain ripples on water and
  on wet ground, the game's rain splashes and the Atmosphere pack's rain rings are no longer spawned (26.x builds).
  The rule is matched against the shader pack's name; `shaders.hidden_particles_by_pack` in
  config/modpack-patches.properties changes it (format `Eclipse=minecraft:rain,vf_atmosphere:rain_ring`,
  several packs separated by `;`, empty = off). Also with Bliss and with Complementary Unbound without Euphoria
  Patches (rule `Unbound&!Euphoria`: texts joined by `&` must all be in the name, a `!` text must not be).
- **Elytra Contrails module on 26.4: also Elytra Contrails 1.6.11.** The 26.4 jar only accepted 1.6.10, so with
  1.6.11 (the version in the 26.4 pack) the module stayed off. Checked against the 1.6.11-26.4 jar: every hooked
  call is still in the same method with the same signature (`gatherEntityTrailsInIterable` has one more argument,
  which the module doesn't touch), and the work the module skips is still done the same way.

## 1.0.1

- **Skyboxify module: still Skyboxify 3.4 only.** Skyboxify 3.6 asks the game for the compiled pipeline itself when
  it draws (`SkyboxRenderer.endFrame`), which is what the module did for 3.4, and the method the module hooked no
  longer makes that call. With 3.6 the module stays off and the log says so.
- **Extreme Sound Muffler module (26.1.2 to 26.4):** sounds that only a resource pack defines, such as the two wind
  sounds of the Vanilla Finest Atmosphere pack (`vf_atmosphere:sandstorm.soft_wind`, `…strong_wind`), are in
  ESM's All list. ESM fills that list from the game's sound registry, which a resource pack cannot add to, so they
  only appeared under Recent after they had played. Muffling them already worked. The list is checked again when
  resource packs are switched or reloaded. Made for ESM 4.04 (26.1.2), 4.05 (26.2), 4.06 (26.3) and 4.07 (26.4);
  reached by name, nothing compiled against it.
- **Shader particles module (26.1.2 to 26.4, needs Iris):** while an Iris shader pack is in use, the Nether and End
  haze of the Vanilla Finest Atmosphere pack (`vf_atmosphere:nether_haze`, `vf_atmosphere:end_haze`) is not spawned. With a shader pack it is
  hardly visible but still costs frame rate, and a resource pack cannot tell that a shader pack is in use. The
  particle is dropped in the game's own `ClientLevel.doAddParticle`, so Polytone is not touched; the haze returns
  when the shader pack is switched off. The list of particles is a setting (`shaders.hidden_particles`), the module
  goes off with `shaders.hide_particles=false`.
- **LambDynamicLights module (all versions, needs LambDynamicLights, Iris and Fabric API):** while an Iris shader
  pack is in use, LambDynamicLights' First-Person light source is switched off, and switched back on when the shader
  pack is switched off (shader packs light up what you hold by themselves). Only what the module switched off is
  switched back on; an option that was off before stays off, also across a restart. Off with
  `lambdynlights.first_person_follows_shaders=false` in the settings file. Made for LambDynamicLights 4.8 to 4.14 as
  the packs ship it; reached by name, nothing compiled against it.
- **26.3: newer mod versions accepted** (checked against the new jars): Elytra Contrails 1.6.11 (the trail hooks are
  in the same methods; 1.6.11 moves entity trails into `gatherEntityTrailsInIterable`, which the module already
  covers), Atmospherics 2.6.9 (its air haze still has no Improved Transparency pipelines, so the fallback stays
  needed) and Immersive Storms 1.8.1 (the sand grain size call is unchanged).
- **Next music track module (all versions, always on, needs Fabric API):** key binding "Next music track"
  (category "Music", unbound) that stops the background music and starts a new track picked by the game for
  the current situation. Off when Simple Music Control is installed.
- **Minecraft 26.4:** new jar `vanilla-finest-fixes-*+mc26.4.jar`, made from the 26.3 one. The module versions
  are the same as on 26.3; most of those mods have no 26.4 build yet, so their modules stay off until a build
  in a listed version turns up. Left out: the Atmospherics module (26.4 no longer has the particle pipeline
  lookup it hooked) and the Skyboxify module (26.4 changed how pipelines are compiled); both mods have no 26.4
  version. Changed for 26.4: the Vulkan device hook passes the two new arguments of `GpuBackend.createDevice`
  on unchanged, and the Flashback module reads a button's visibility through `isVisible()`.
- **Skin Shuffle module: Skin Shuffle 2.15 (26.3, 26.2).** 2.15 makes the preview head follow the mouse with
  Entity Model Features itself, so our part for that (and the preview hooks it needs) stays off with 2.15;
  it has its own key, `skinshuffle.preview`, listing only the earlier versions. 2.15 draws the button
  preview as a widget of its own: on the title screen it is moved together with the button onto the bottom
  row, and its player stands 8 pixels lower, as before. The key numbering and the greyed key button work
  on 2.15 unchanged.
- **Skin Shuffle module: Skin Shuffle 2.16 (26.2, 26.4).** Same classes as 2.15 where the module hooks in. On
  26.4 the game's cycle button builder takes a listener of another type, so the greyed key button hook
  names both forms; before, it would have done nothing there.
- Enchanted's Sodium Options module: the tooltip position uses Java's `Math.clamp` (26.4 removed the game's
  integer `Mth.clamp`); same result on every version.

## 1.0.0

First version. The fix modules of Vanilla Finest Helper (never published) moved here; the helper keeps
the folder features. Mod id `vanilla-finest-fixes`, one jar per Minecraft version (1.21.1, 1.21.11,
26.1.2, 26.2, 26.3). It provides `better-clouds-toggle`, `iris-glint-fix`, `voxy-disabler-on-vulkan` and
`particle-transparency-fix` (as far as that version contains them), so Fabric refuses to load it
together with those old mods. Each module only runs when its mod is installed in a version it was made
for; the log lists the active modules at start-up ("... module active") and says why a module is off
when its mod has another version.

- **Iris (all versions):** Improved Transparency (Fabulous graphics on 1.21.1) is turned back on when
  shaders are disabled, if Iris turned it off for them. **26.3:** the enchantment glint crash of Iris
  1.11.7 ("Close the existing render pass") is fixed.
- **Better Clouds (all versions):** toggle key (F9 in the packs), the "Mellow (auto)" preset is chosen
  automatically while a Mellow shader pack is on (also when the game starts with one already on), and clouds are hidden behind Voxy's distant terrain
  (26.2: Better Clouds 1.14 compared its clouds with Voxy's depth on the wrong scale, and with a placeholder
  projection instead of Voxy's, while a shader pack was on). 26.2: Better Clouds 1.14 no longer adds another "Default" preset on every start, and the
  selected preset (such as "Mellow (auto)") stays selected when it re-sorts its presets.
- **Flashback 0.43 (26.3, 26.2):** the replay button sits in the title screen's row of icon buttons, the same size,
  and the row is centred again (from Flashback Settings 1.6.0, MIT, Ayden100). Off when Flashback Settings is
  installed, which does it with its own setting.
- **Elytra Contrails (all versions):** trails are only sampled for players and entities that have them
  switched on, and only players are looped over.
- **Touch'n Motion 1.0.5 (all versions):** a seated player's head follows where the player faces, with
  every third-person camera mod.
- **Atmospherics 2.6.8 (26.3):** AirHaze particles get Improved Transparency pipelines, so they no
  longer crash the game with Improved Transparency on.
- **ImageIO (all versions):** ImageIO's disk cache is off, so mods reading images through ImageIO no
  longer write a temp file per image.
- **Button focus (all versions):** a button or slider clicked with the mouse no longer stays highlighted
  until something else is clicked (Minecraft bug MC-259387, since 1.19.4). Keyboard navigation works as before.
  This module needs Fabric API and stays off when Button Fix is installed.
- **Enchanted's Sodium Options (26.3 1.4.1 and 1.4.2, 26.2 1.3.1, 26.1.2 1.3.2, 1.21.11 1.1.8):** its option tooltips are drawn as normal Minecraft tooltips, wrapped to at most half the screen (Enhanced
  Tooltips' limit), so longer texts no longer leave single words on their own lines.
- **Baby chicken subtitle:** the baby chicken's hurt sound gets its subtitle ("Chick hurts"): vanilla's sound
  asks for `subtitles.entity.baby_chicken.hurt`, but the game only has a text for `…hurts`, so the subtitle
  showed the key.
- **Immersive Storms 1.8.0 (26.3, 26.2, 26.1.2):** sandstorm grains are much smaller (dust size 2.2 instead of the
  largest, 4): a fresh grain is about one block pixel across.
- **Cull Leaves 4.1.2 (26.3, 26.2, 26.1.2):** the check that skips leaf blocks covered on all six sides
  (switched on by Better Leaves and Mizuno's leaves) creates no temporary objects. Cull Leaves made seven
  per leaf block in every chunk rebuild. The same leaves are hidden; the face test now gets the neighbour's
  own position instead of the leaf's.
- **Skin Shuffle (26.3 2.14, 26.2 2.13, 26.1.2 2.11, 1.21.11 2.10):** with Entity Model Features and a resource pack that animates the player
  model, the head of the player in Skin Shuffle's preview follows the mouse again.
- **Skin Shuffle (same versions):** the preview no longer shivers. On the title screen its button is level with the
  bottom row of buttons, and the preview player stands closer to the button (title screen and pause menu).
- **Skin Shuffle quick-change keys (same versions):** the first nine skins answer the keys "Preset Keybind 1" to
  "Preset Keybind 9" in the order they stand on Skin Shuffle's screen; skins after the ninth have no key.
  Skin Shuffle gave new skins no key, so the keys did nothing until each skin was set up by hand. The
  numbers follow the list when skins are added, deleted or moved. On a skin's edit screen the key button
  shows the key itself, greyed out, with a tooltip that says where the number comes from ("Quick Changer
  Keybind: Ctrl + 2"; with Multi Key Bindings its modifiers come first, short). Skin Shuffle itself always
  showed "Keybind ID: None" there.
- **Weather (26.3, 26.2, 26.1.2, 1.21.11):** Weather Effect Radius goes up to 15 (Minecraft: 10), also on
  Sodium's video settings page.
- **Head Browser 2.6.x (26.2, 26.1.2, 1.21.11):** only in creative while in a world: taking heads (Head
  Browser also allowed it in survival singleplayer), the browse key and the pause-screen button.
- **Voxy (26.2, 26.3):** the game stays on Vulkan with Voxy installed and Voxy is switched off for that
  session.
- **Voxy shader patch (26.2, 26.3):** when Voxy's version of a shader pack's program uses a uniform that Voxy left
  out, the uniform is declared with the pack's own default (0.0), so the program compiles. Complementary Unbound
  r5.10.1 (plain and with Euphoria Patches 1.11.6) failed this way in the End on 26.3 ("undefined variable
  inIceCaves"), and Voxy posted the error in chat.
- **Voxy resize refresh (26.3, Voxy 0.2.20):** with a shader pack on, Voxy's distant terrain is slow after a world
  is opened or the shader is reloaded, and stays slow until the window is resized (on the test system Voxy's opaque
  pass took about 2.3 ms of GPU time instead of about 0.6 ms for the same terrain; the cause is not known). After a
  new Voxy renderer has drawn its first 30 frames, the game is now taken through a resize once: its framebuffer is
  reported one pixel row lower for one tick, then at the real size again. The window itself is not touched, and
  the GUI (scale, open screen, mouse position) is left out of it. `voxyResizeRefresh` in
  `config/vanilla-finest-fixes.properties` chooses how: `buffers` (default), `window` (fullscreen is really toggled
  twice) or `off`; `voxyResizeRefreshDelayFrames`, `voxyResizeRefreshTicks` and `voxyResizeRefreshPixels` change
  the numbers.
  The other size stays until Voxy has drawn 3 frames with it (`voxyResizeRefreshFrames`), not only for one tick:
  when a frame took longer than a tick, the game ran two ticks in a row and both sizes were reported before a frame
  was drawn, so nothing was resized. The "done" line in the log says how many frames Voxy drew at the other size.
- **Window resize refresh (26.3):** 40 ticks after a world is on screen, while the game is in a plain window, the
  real window is made one pixel row lower and stays that way; the next world load takes the row back. On the test
  system a world loaded in a window ran at 61 to 66 fps after F11 where a fullscreen start reaches 88, until the
  window was resized after the world load. Tested: one row is enough, but fullscreen has to be entered from the
  changed size. `windowResizeRefresh` (`on`, `off`), `windowResizeRefreshDelayTicks`, `windowResizeRefreshPixels`.
- **Skyboxify 3.4 (26.3):** with a shader pack on, the sky layers of Skyboxify (for example Esperial End Sky) are
  drawn by the shader pack's sky program. Before, Skyboxify fetched its pipeline before Iris takes over the shaders
  for the frame, so the layers went into the shader pack's colour buffer with Skyboxify's own shader; with Mellow
  the Esperial End sky came out about three times as bright as without a shader.
- **Menu pictures inside out with a shader pack (26.2, Iris 1.11.2):** after a restart with a shader pack selected,
  Skin Shuffle's player on the title screen (and the other small entity pictures in menus) showed the back of the
  head and the inside of the body, because Iris 1.11.2 also switches the depth convention for the menus. While
  such a picture is drawn, Iris now sees no shader pack, as Iris 1.11.4 and newer do by themselves.
- **Polytone (26.2, 26.1.2):** leaving a world no longer logs "Rendersystem called from wrong thread": Polytone's
  cleanup of its coloured light textures runs on the main thread instead of the network thread, so the textures
  are freed and the other mods' log-out steps run too.
- **Polytone and MaLiLib (26.1.2):** Polytone 26.1.2-6.9.4 put its coloured light code into MaLiLib's terrain
  shader, whose own uniform block has a member of the same name as the game's Globals block (`UseRgss`), so the
  shader did not link and the game stopped loading its resources. Other mods' shaders are now left alone unless
  they import Globals themselves, as Polytone 26.2 does by itself.
- **Flashback 0.50.0** (26.3): checked and accepted by the Flashback module (replay button in the icon row).

The translation modules that earlier test builds had (hard-coded texts, data pack texts, shader menu
texts and the Iris language fix, Extreme Sound Muffler's lists, the Axiom and Flashback editor language, Gnetum's
page) are now in [Vanilla Finest Translations](https://github.com/Hiveko75/modpack-translations).
