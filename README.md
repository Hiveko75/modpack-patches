# Vanilla Finest Fixes

Client-side fixes and small tweaks for the mods in the Vanilla Finest modpacks, in one Fabric mod. Each
fix is bound to the mod versions the packs ship, so this mod changes with the packs. It replaces Better
Clouds Toggle, Iris Glint Fix, Voxy Disabler on Vulkan and Particle Transparency Fix.

The players' side of the packs (folders and the setup screen) is a separate mod,
[Vanilla Finest Helper](https://github.com/Hiveko75/vanilla-finest-helper). Everything about translations
(texts made translatable, shader menu texts, the Hungarian resource packs) is in
[Vanilla Finest Translations](https://github.com/Hiveko75/vanilla-finest-translations); only English
corrections stay here (the baby chicken's hurt subtitle, "Chick hurts").

Each module only runs when the mod it works with is installed, **in a version the module was made
for**. Without that mod, or with another version of it, the module does nothing and the game starts
normally. At start-up the log lists every module that is active, for example `Elytra Contrails
module active`, and a module whose mod has another version says why it is off, for example
`Elytra Contrails module off: made for Elytra Contrails 1.6.10, found 1.6.11-26.3`.

## Version check

The versions are listed per Minecraft version in
`platform/mc<version>/resources/vanilla-finest-fixes.modules.properties`, compared with the number
part of the mod's version (`1.6.10` for `1.6.10-26.3`):

- Modules that change a mod's code or work around a bug of one version need that exact version:
  Elytra Contrails, Touch'n Motion (1.0.5), Voxy, Atmospherics (2.6.8), Enchanted's Sodium Options
  (1.4.1, 1.4.2), Cull Leaves (4.1.2), Skyboxify (3.4, 26.3), Extreme Sound Muffler (one version per
  Minecraft version) and Iris' glint fix (1.11.7). When that mod is updated, the module switches itself off until it is checked against the
  new version and added to the list.
- Modules that only read a mod's settings by name accept the same minor version: the Iris
  transparency restore (for example Iris 1.11.x) and Better Clouds (for example 1.15.x).
- ImageIO, Button focus and Next music track aren't tied to a mod and are always on (Button focus and Next
  music track need Fabric API).

| Minecraft | Iris | glint fix | Better Clouds | Voxy | Elytra Contrails | Touch'n Motion | Atmospherics | Ench. Sodium Options | Head Browser | Cull Leaves |
|---|---|---|---|---|---|---|---|---|---|---|
| 26.4 | 1.11.x, 1.12.x | 1.11.7 | 1.15.x, 1.16.x | 0.2.20 | 1.6.10 | 1.0.5 | – | 1.4.3 | – | 4.1.2 |
| 26.3 | 1.11.x | 1.11.7 | 1.15.x | 0.2.20 | 1.6.10 | 1.0.5 | 2.6.8 | 1.4.1, 1.4.2 | – (own port) | 4.1.2 |
| 26.2 | 1.11.x | – | 1.14.x | 0.2.19 | 1.6.9 | 1.0.5 | – | – | 2.6.4 | 4.1.2 |
| 26.1.2 | 1.11.x | – | 1.13.x | – | 1.5.1 | 1.0.5 | – | – | 2.6.4 | 4.1.2 |
| 1.21.11 | 1.10.x | – | 1.13.x | – | 1.4.9 | 1.0.5 | – | – | 2.6.1 | – |
| 1.21.1 | 1.8.x | – | 1.13.x | – | 1.4.7.5 | 1.0.5 | – | – | – (own port) | – |

## Iris module (needs Iris)

- **Better transparency comes back after shaders.** Iris switches Minecraft's better transparency
  off whenever a shader pack is enabled, but never switches it back on. This mod remembers that
  Iris switched it off and switches it back on when shaders are disabled. If it was off before
  shaders were enabled, it stays off.
  - 1.21.11 and 26.x: the *Improved Transparency* option.
  - 1.21.1: the *Fabulous!* graphics mode (Iris lowers it to Fancy).
  - The flag is kept in `config/vanilla-finest-fixes.properties`, so it also works after a restart
    with shaders on.
- **Enchantment glint crash fix (26.3 only).** Iris 1.11.7 can crash with "Close the existing
  render pass before performing additional commands" while it loads the glint texture
  ([IrisShaders/Iris#3390](https://github.com/IrisShaders/Iris/issues/3390)). The glint textures
  are now loaded at the start of every frame, before any render pass. Older Iris versions don't
  look the texture up there, so they don't need it.

## Better Clouds module (needs Better Clouds and Fabric API)

- **Toggle key** for Better Clouds' *Enable* option (*Controls → Key Binds → Better Clouds →
  Toggle Better Clouds*, unbound by default). The key name is the same as in Better Clouds Toggle,
  so an existing binding is kept.
- **Mellow cloud preset:** with a Mellow shader pack active, a Better Clouds preset made for Mellow
  ("Mellow (auto)") is selected, and the previous one comes back afterwards.
- **Preset list (26.2, Better Clouds 1.14):** Better Clouds 1.14 added another "Default" preset on every
  start and lost the selected preset when it re-sorted the list (so "Mellow (auto)" turned back into a
  "Default"). Duplicates are removed by key, as Better Clouds 1.15 does, and the selected preset stays
  selected; existing duplicates disappear on the next start.
- **Voxy cloud depth:** turns on Better Clouds' built-in Voxy support, so with shaders clouds are
  hidden behind distant Voxy terrain. On 26.2 (Better Clouds 1.14) that support is already on but
  compared its cloud depth with Voxy's on the wrong scale while a shader pack is on (Iris 1.11.2 makes
  Minecraft and Voxy use the -1..1 depth range, and Better Clouds 1.14 only allows for that with
  Distant Horizons), and it never used Voxy's projection at all (without Distant Horizons it took a
  placeholder matrix from its Distant Horizons support instead), so clouds were drawn over distant
  mountains. Fixes gives it the range and Voxy's projection, as Better Clouds 1.15 does by itself.

## Elytra Contrails module (needs Elytra Contrails)

Elytra Contrails samples trails up to 60 times per second. Each time it loops over every rendered
entity, and for every flying player and every entity with a trail config it renders the model once
more to find where the trails start. It does that even when those trails are switched off ("Enable
Trail" off, for example "Enable Other's Trails"): switched-off trails are only hidden when drawn.

- **Player trails:** only players are looped over, not every entity.
- **Switched-off trails:** players whose trails are off are not sampled at all, unless a resource pack
  has trail configs for elytra or player models, or another mod uses the Elytra Contrails API (those
  can switch single trails back on). Then, as for other entities, an entity whose trails all turn out
  to be off is skipped and checked again a second later, so a settings change applies within a second.
- **Player model trail spawners** (1.21.11 and 26.x; Elytra Contrails for 1.21.1 doesn't have
  them): with "EMF Model Support" on, every sample of a flying player also
  rendered and animated the whole player model a second time, only to look for EMF trail spawner bones.
  When it finds none for a player, that search is skipped for the next 5 seconds (same empty result),
  then checked again. In a full spark profile this was more than half of Elytra Contrails' cost.
- **First person** (1.21.11 and 26.x): with "Always Snap Trail" on, the mod builds the flying player's
  model once more on every frame to find the wing tips, although only "Max Samples Per Second" of those
  results become trail points. The others only move the newest end of the trail to the wing tip. In
  first person that end is not drawn: "Fade First Person Trail" hides every part of your own trail
  younger than "First Person Fade Time". So in first person the wing query now runs only on the frames
  that record a point (with the packs' settings at 120 fps: about 20 times a second, not 120).
  - It is skipped only while all of this holds: the frame records nothing; "Always Snap Trail" and "Fade
    First Person Trail" are on; it is your own trail, the camera is in first person and looks through
    your player (the same test the mod uses for the fade); and the three newest recorded points are
    all younger than the fade time minus 10 ms. With a fade time too short for the sample rate (for
    example 10 samples per second and 0.2 seconds) nothing is skipped.
  - Unchanged: how often points are recorded, third person, other players and entities, EMF trail
    spawners (they are read on every recording frame), and the check that ends a trail when you stop
    flying or get too slow. Switching the camera takes effect on the next frame.
  - Left to the next recording frame, at most one sample later: ending a trail because the elytra model
    or its emitters changed.
  - Read from the mod's code, not seen in game: the width ramp at the start of the trail is measured
    from up to one sample further back, which can only reach the drawn part at low speed.
  - `elytratrails.first_person_snap_skip=false` in `config/vanilla-finest-fixes.properties` switches this
    off, to compare; the file is read again within a second.
  - Not on 1.21.1: Elytra Contrails 1.4.7.5 has no wing query. In first person it draws the whole player
    into a throw-away buffer inside the game's level renderer on every frame.
- **Wing query without the armor layer** (1.21.11 and 26.x): to find the wing tips, the mod has the game draw
  the flying player once more into a list of its own, and then looks in that list for the elytra model only. The
  game's armor layer was drawn into it all the same, with trims and glint. In that private draw the armor layer
  is now left out.
  - Unchanged: what is drawn on screen, every other layer, an armor layer that is a mod's own class, a player
    renderer whose wings are not drawn by the game's own wings layer, and the mod's separate player model
    search for EMF trail emitters, which keeps every layer.
  - `elytratrails.wing_query_without_armor=false` switches it off, to compare.
- **Wings still unfolding** (26.2 to 26.4, Elytra Contrails 1.6.x): for the first ten ticks of a glide the wings
  are drawn smaller than full size, and the mod starts no trail: its wing query draws the player, sees the wing
  scale below 1 and answers "not valid on this frame". After the mod gave that answer once in a glide of your
  own player, the same answer is given for the rest of the unfolding without the draw. The first query after
  the wings are open runs as always.
  - "Still unfolding" is worked out as the game does it for the wing scale. If another mod opens the wings
    faster than the game does, the trail would start later by the difference. Whether a mod in the packs does
    that was not checked.
  - Not with Customizable Player Models installed. Not on 26.1.2 and 1.21.11: Elytra Contrails 1.5.1 and 1.4.9
    have no such answer.
  - `elytratrails.unfolding_reuse=false` switches it off, to compare.
- **First wing query at world entry** (1.21.11 and 26.x): the first wing query of a session is slow, because
  the mod's sampler and the game's code for drawing a player into a private list run for the first time. That
  used to fall on the first frames of the first glide. Now one query is run in the first three seconds after
  your player appears in a world, if you wear or carry an elytra, on a sampler made for it and thrown away, so
  no trail, cache or list of the mod is touched. Once per session; when it does not apply (no elytra,
  spectator, already gliding, Customizable Player Models), it is decided again for the next world, dimension
  or respawn. The log says how long it took.
  - On the same occasion two of the game's classes that the armor layer needs are loaded by name where they
    exist under those names (26.x; both from 26.3 on). The wing query used to load them through the armor
    layer.
  - `elytratrails.world_entry_warm_up=false` switches it off, to compare.
- **Trail pipelines during resource loading** (26.4 and 26.4.1 with Elytra Contrails 1.6.11).
  By default Minecraft prepares the styles in your enabled player profiles. The same list feeds
  the float warm-up in builds of CBBG that include it. This adds work at load time to avoid
  first-use compilation during flight. Minecraft treats these pipelines as required during reload.
  - In `config/vanilla-finest-fixes.properties`, set `elytratrails.pipeline_warm_up=false` to skip this
    step or use `all` for all four styles if packs or other players override the defaults.
    The default is `true`. Reload resources after a change. If a shader fails at startup, switch
    this off before restarting. No change to the Improved Transparency setting is needed.
- **CBBG's float pipelines during resource loading** (26.3 with Elytra Contrails 1.6.11 and CBBG 1.5.0). On 26.3
  the game already prepares the trail itself, but CBBG makes a second, 16-bit copy of each pipeline at its first use,
  which can fall into the first flight. When a resource load ends, before the title screen, the module asks CBBG for
  the copies of the trail and of 16 pipelines of the game that a flight uses (armor, items, entities, glint, text).
  They stay in the game's own pipeline cache until the next reload.
  - `elytratrails.pipeline_warm_up` in `config/vanilla-finest-fixes.properties`: `true` (the default) for all of it,
    `trail` for the regular trail alone, `false` for nothing. A change counts from the next resource reload (F3+T).
  - No new copy is started after 180 ms; what is missing then is made at first use, as before. The log says how many
    were prepared and how long it took.
  - Skipped while a shader pack is loaded, and when your own trail is off, glowing, wireframe or not translucent.
    With another version of CBBG, or without it, only the regular trail is asked for.
  - With Improved Transparency on, the game draws the trail with other pipelines, which are not prepared here.
- Entities with a trail that is on, like arrows with the built-in Arrow Trails pack, are sampled
  exactly as before.

Made for the Elytra Contrails versions in the packs: 1.6.10 and 1.6.11 (26.3, 26.4), 1.6.9 (26.2), 1.5.1 (26.1.2),
1.4.9 (1.21.11) and 1.4.7.5 (1.21.1, which only has player trails).

## Not Enough Animations module (needs Not Enough Animations)

For every player model it draws, Not Enough Animations asks each of its animations whether it applies,
and only then compares their priorities. The freezing animation answers by walking over every block
inside the player's box, looking for powder snow. While the player glides that answer cannot matter:
the mod's elytra animation is always on, has priority 3000 against the freezing animation's 400 and
takes every body part. So while the pose is the gliding one, the freezing animation is told "no"
before it looks at the blocks. What is drawn stays the same.

Elytra Contrails draws the gliding player's model once more on its own, so in third person this ran
twice a frame. Made for Not Enough Animations 1.12.8, which every pack has (all six Minecraft
versions).

## Touch'n Motion module (needs Touch'n Motion)

Touch'n Motion 1.0.5 turns a seated player's head (riding a horse, in a minecart, leaning on a fence, in
a cockpit) towards the camera's direction. With Leawind's Third Person the camera moves around the
player freely, so the rider looked in the wrong direction, and it looked wrong with shoulder cameras
too. The head now follows the player's own facing again, as in 1.0.4, with every camera mod (Shoulder
Surfing included). Made for Touch'n Motion 1.0.5, which has the same code on every Minecraft version.

## AsyncParticles with shaders (needs AsyncParticles 26.4.2.0; 26.4)

Iris 1.12.5 gives particles an extended vertex format while a shader pack is in use: Minecraft's particle format plus
an `mc_Entity` attribute (`IrisVertexFormats.PARTICLE`; Iris 1.12.4 and older have none). It hands that format out
from `RenderPipeline.getVertexFormatBinding` during world rendering. AsyncParticles' GPU drawing
(`GpuParticlePipelines.of`) accepts only Minecraft's own particle format and throws "Invalid vertex format", so with
GPU acceleration on, the game crashed as soon as a GPU-drawn particle was on screen with any shader pack (18 Dec,
26.4.1, Mellow in the End; AsyncParticles issue #288).

The module runs `GpuParticlePipelines.of` with Iris' own switch for this, `ImmediateState.skipExtension`, turned on,
and sets it back afterwards. AsyncParticles then sees the pipeline's own format and builds its GPU pipeline as it did
with Iris 1.12.4, and GPU acceleration stays on with shaders. The GPU pipeline's vertex format is not one Iris
extends. Iris gives a shader input that the vertex data doesn't have (`mc_Entity` here) a fixed zero, which is also
what Iris writes for a particle without an id, so shader packs see GPU-drawn particles as they did with Iris 1.12.4:
without Iris 1.12.5's per-particle id. Without Iris, or with an Iris that has no such switch, nothing changes. Read
from the AsyncParticles 26.4.2.0 source and the Iris 1.12.5 jar; tested in game on 18 Dec (26.4.1, Mellow, GPU
acceleration on: no crash).

## Atmospherics mist lock (needs Atmospherics 2.6.9; 26.4)

Atmospherics 2.6.9 for 26.4 keeps its live mist particles in a plain list (`AmbientMistParticle.ACTIVE`). A new mist
particle adds itself to it, and the air haze drawing walks it every frame (`extractAirHaze`, which also drops dead
entries), as does `hasNearbyActive`. With AsyncParticles the particles are made on AsyncParticles' own thread, so the
drawing could walk the list while it grew, and the game crashed with a ConcurrentModificationException (18 Dec, 26.4.1,
in `extractAirHaze`). The module puts one lock around the three places that touch the list: the lookup and add in the
constructor, and the whole of `extractAirHaze` and `hasNearbyActive`. Read from the 2.6.9 jar; not tested in game. The
lock is let go when the method returns, so a method that ends with an error keeps it; a thread therefore waits at most
two seconds for it, and after that the module turns itself off for the session (a warning in the log) instead of
freezing the game. The
26.3 build of 2.6.9 has no air haze drawing and does not need it. The log says "Atmospherics module active (its mist
particle list is locked ...)".

## Atmospherics module (needs Atmospherics 2.6.8; 26.3)

With Improved Transparency on, Minecraft 26.3 draws translucent particles with order-independent
transparency, and every particle layer needs its own set of pipelines for that. Atmospherics 2.6.8
creates its AirHaze (ambient mist) particle layer without them, so the game crashes ("OIT pipeline set
for particle layer not specified"). This module gives the mist matching pipelines: Minecraft's own
transparency particle pipeline with Atmospherics' look (no alpha cutoff, no face culling) and additive
blending, like the mist's normal blending. Any other particle layer without them gets Minecraft's
translucent particle pipelines instead of crashing. Reported to the Atmospherics author; only applied
with 2.6.8, so a fixed version is left alone. Replaces the separate Particle Transparency Fix mod.

## ImageIO module (always on)

Java's ImageIO buffers images it reads from a stream in a temporary file on disk by default. Xaero's
World Map reads block textures that way on the render thread whenever it meets a block it hasn't
coloured yet, so exploring created and deleted a temp file per texture, which showed up in spark as
frame hitches (about 10% of the slow frames). Vanilla Finest Fixes turns that cache off at start-up
(`ImageIO.setUseCache(false)`), so ImageIO buffers in memory instead. This helps every mod that reads
images through ImageIO, so it isn't tied to one mod; block textures are tiny, so memory use doesn't
change noticeably.

## Button focus module (always on, needs Fabric API)

Since Minecraft 1.19.4 a button or slider clicked with the mouse keeps the keyboard focus, so it stays
drawn highlighted (white outline, or the resource pack's focused look) until another widget takes the
focus ([MC-259387](https://bugs.mojang.com/browse/MC/issues/MC-259387)). The module clears the screen's
focus right after a mouse click on a button, and after the mouse button is let go on a slider, so the
widget looks normal again. It works on every screen that uses Minecraft's own buttons and sliders, also
mods' settings screens. Moving the focus with Tab and the arrow keys works as before.

The idea comes from the mod Button Fix by loonz8 (LGPL-3.0); the module is written here on its own, with
Fabric API's screen events. It stays off when Button Fix itself is installed.

## Next music track module (always on, needs Fabric API)

Adds the key binding "Next music track" (category "Music", unbound by default). Pressed while playing, it
stops the background music and starts a new track at once. The game picks the track from the music that
fits the moment (biome, dimension, creative mode), the same way it picks the next track by itself, so
resource packs that change the music lists or their weights (for example Fair Melodies) apply as usual.
On 1.21.11 and newer the game's own "Now playing" notice shows the new track when it is switched on
in the options (1.21.1 has no such notice). The key works like every other key binding, so not while a
screen is open (pause menu, title screen).

The idea comes from Simple Music Control by pajic (MIT); the module is written here on its own. It stays
off when Simple Music Control is installed, which has its own key for this.

## LambDynamicLights module (needs LambDynamicLights, Iris and Fabric API)

While an Iris shader pack is in use, LambDynamicLights' **First-Person** light source is switched off, and it is
switched back on when the shader pack is switched off. Shader packs light up what you hold by themselves, so with
both on a held torch lights the surroundings twice; LambDynamicLights' own tooltip recommends switching the option
off with such shaders. The module does that by itself, so no key or visit to the settings is needed.

- Only the first-person light changes. Dropped items, other players and entities keep their dynamic light.
- The module only switches back on what it switched off itself. If you had First-Person off before, it stays off.
  This also holds across a restart (it notes its own switch in `config/vanilla-finest-fixes.properties`).
- While a shader pack is in use the option is kept off, also when it is switched on by hand.
- `lambdynlights.first_person_follows_shaders=false` in `config/vanilla-finest-fixes.properties` switches the module
  off; the file is read again when it changes.

It is the option on LambDynamicLights' own settings screen, changed through its own setter, so LambDynamicLights
saves it and drops the player's light at once. Checked twice a second. Made for LambDynamicLights 4.14 (26.4),
4.13 (26.3), 4.12 (26.2), 4.11 (26.1.2), 4.9 (1.21.11) and 4.8 (1.21.1); nothing is compiled against it or Iris, and
if the option or Iris' shader pack state cannot be reached the module turns itself off with a line in the log.

## Shader particles module (needs Iris; 26.1.2 to 26.4)

While an Iris shader pack is in use, the particles listed in the settings are not spawned. By default that is the
haze of the Vanilla Finest Atmosphere resource pack, drawn through Polytone as GPU particles. In 26.3, where the
Polytone GPU particles module draws them after the shader pack, it depends on the shader pack: the Nether haze
(`vf_atmosphere:nether_haze`) is spawned only with Mellow, which has no Nether haze of its own, and the End haze
(`vf_atmosphere:end_haze`) with every shader pack but Eclipse and Bliss, which have their own. The Overworld haze
and the mist stay with all of them. In the other versions, or
with a Polytone version that module was not made for, or when that module is switched off or has turned itself off,
GPU particles are not seen with a shader pack at all, so all
four are left out (`vf_atmosphere:nether_haze`, `vf_atmosphere:end_haze`, `vf_atmosphere:overworld_haze`,
`vf_atmosphere:overworld_mist`). A resource pack cannot tell that a shader pack is in use, so this module does it.

- The particles are dropped where the game adds a particle to the world (`ClientLevel.doAddParticle`, which every
  way of spawning a particle on the client ends in). Polytone itself is not touched, and nothing is reloaded.
- Haze already in the air when the shader pack is switched on lives out its time (six seconds). When the shader
  pack is switched off, the haze comes back as it is spawned again.
- What stays: Polytone still works out where haze would appear. The drawing and ticking of the particles is what
  goes away.
- `shaders.hide_particles=false` in `config/vanilla-finest-fixes.properties` switches the module off;
  `shaders.hidden_particles=` takes the particle ids, separated by commas (default as above).
  `shaders.hidden_particles_by_pack=` holds the rules for single shader packs, for example
  `!Mellow=vf_atmosphere:nether_haze;Eclipse=vf_atmosphere:end_haze`: the text before the `=` is looked for in the
  shader pack's name, `&` joins several texts that must all be there, and `!` means the text must not be there.
  The file is read again when it changes.

Iris' shader pack state is read by name twice a second (`IrisApi.isShaderPackInUse()`); nothing is compiled against
Iris, and if the state cannot be reached the module turns itself off with a line in the log. Not in the 1.21.11 and
1.21.1 jars: the Atmosphere pack is not made for those versions yet, and the game adds particles differently there.

## Voxy module (needs Voxy; 26.2 and 26.3)

Voxy only renders with OpenGL and forces Minecraft onto OpenGL even when Vulkan is selected. With
this module the game stays on the selected Vulkan graphics API and Voxy is switched off for that
session. On OpenGL nothing changes. It does not make Voxy work on Vulkan.

**Shader packs' Voxy shaders:** a shader pack lists the uniforms its Voxy shader needs. Voxy leaves out
any that Iris does not provide on this Minecraft version, and the pack's own default for it is not part
of Voxy's shader, so the shader fails to compile ("undefined variable"), Voxy draws distant terrain
without the shader pack and posts the error in chat. Complementary r5.10 on 26.3 does this with
`inIceCaves` (ice caves only exist from Minecraft 26.4; its `voxy.json` only asks for it on 26.4, but
its volumetric light code uses it from 26.2 on). Vanilla Finest Fixes declares such uniforms as
`const float NAME = 0.0;` in front of the pack's code (the pack's own default): every uniform the pack
asked for that Voxy left out, plus a short list of known ones like `inIceCaves`, but only when the shader
uses it and declares it nowhere, so a shader that already compiles is never changed. The log names
the uniforms once ("Voxy shader fix: …").

**Resize refresh (26.3, Voxy 0.2.20 only):** on the test system (RTX 5090, 3840x2160, Iris 1.11.7,
Complementary Unbound + Euphoria Patches) a newly created Voxy renderer, after joining a world, after a
shader reload, or after Voxy or its rendering was switched off and on, needs about 2.3 ms of GPU time for
its opaque pass. The same quads take about 0.6 ms once the window was resized and resized back (leaving
and re-entering fullscreen). The cause is not known, and telling only Voxy about another size did not help.
So after a new Voxy renderer has drawn its first 30 frames, the whole game is taken through a resize once.
`voxyResizeRefresh` in `config/vanilla-finest-fixes.properties` chooses how:

- `buffers` (default): the game is told that its framebuffer is one pixel row lower, through the method the
  window itself uses when its size changes, and one tick later it is told the real size again. The game, Iris,
  Voxy and the other mods resize their buffers twice, as with F11; the window is not touched. In the test one
  percent less height for one tick was enough; half the height for two ticks worked too but showed as a flash.
  The GUI is left out of both calls: with one row less the game would otherwise pick a lower GUI scale for that
  tick where the scale is the largest one that fits (scale 9 at 2160 rows, 6 at 1440, 3 at 720).
- `window`: fullscreen is really toggled and toggled back after 10 ticks, which is what F11 twice does.
- `off`.

`voxyResizeRefreshDelayFrames` (30), `voxyResizeRefreshTicks` (1, or 10 with `window`),
`voxyResizeRefreshPixels` (1, how many pixel rows lower the other height is, `buffers` only) and
`voxyResizeRefreshFrames` (3, `buffers` only) change the numbers. The log says "Voxy resize refresh: …" each time.

With `buffers` the real size is reported again only when the ticks are over and Voxy has drawn that many frames
at the other size (not yet in the released 1.0.0 jar, which waits for the tick alone). The game runs all ticks
that are due and then draws one frame, so after a frame longer than 50 ms two ticks follow each other with no
frame between them; a refresh that waits one tick would then report both sizes before anything was drawn and
resize nothing. The "done" line says how many frames Voxy drew at the other size; if it drew too few within 40
ticks, the real size is reported anyway and the line is a warning.

## Sodium quad getter names (26.3; Sodium 0.9.3-beta.1 with Better Block Entities 1.4.1 or newer)

The 26.3 pack has to stay on Sodium 0.9.3-beta.1: Iris 1.11.7 stops working with newer builds, and
Voxy 0.2.20 needs that Iris. Later builds of Sodium 0.9.3 gave five methods that read a quad's corners
new names (`getX`, `getY`, `getZ`, `getTexU`, `getTexV` became `sodium$getX` and so on; the code inside
them did not change), and Better Block Entities calls the new names from 1.4.1 on. Nothing else in
Better Block Entities 1.5.0 needs a newer Sodium.

The module gives Sodium 0.9.3-beta.1 the five new names; each one calls the old method. It looks at
Sodium's class file first and stays off when the new names are already there, because every build of
0.9.3 reports the same version number. Better Block Entities also asks for Sodium 0.9.3-beta.3 or newer
in its own file; the pack lifts that in `config/fabric_loader_dependencies.json`. Both parts are meant
to go when the pack's Sodium is updated.

## Enchanted's Sodium Options module (1.4.3 on 26.4, 1.4.1 and 1.4.2 on 26.3, 1.3.1 on 26.2, 1.3.2 on 26.1.2, 1.1.8 on 1.21.11)

Enchanted's Sodium Options draws its option tooltips itself, in its own box beside the option list. This
module shows the same text (the option and its value, the description, the performance impact) as a
normal Minecraft tooltip, so it looks like every other tooltip and follows tooltip resource packs and
mods. With the mouse the tooltip follows the pointer; with the keyboard it stays beside the focused option.
The description is wrapped to Enchanted's Sodium Options' own width, but at most half the screen minus 32,
the width Enhanced Tooltips wraps tooltip lines to; otherwise its lines were wrapped twice. The author's
file for 26.4.1 (1.4.3) reports itself as 1.4.2+26.4.1 and has a hook of its own, because its tooltip method
no longer receives the pointer's position.

## Head Browser module (needs Head Browser 2.6.x; 26.2, 26.1.2, 1.21.11)

Head Browser lets a player take any head in a singleplayer world in every game mode (on servers only in
creative), so in survival it is a free source of heads. With this module, in a world that is not in
creative, heads can't be taken, the browse key does nothing and the pause screen has no Head Browser
button (its "Pause button" option reads as off there; the setting is not changed). On the title screen the
browser works as before. The 26.3 and 1.21.1 packs use the packs' own Head Browser ports, which do the
same themselves.

## Immersive Storms module (needs Immersive Storms 1.8.0; 26.3, 26.2, 26.1.2)

Sandstorm grains are much smaller: Immersive Storms spawns them at dust size 10, which Minecraft caps at 4
(the largest dust); the module makes them 2.2 (redstone dust is 1), so a fresh grain is about one block
pixel (1/16 block) across; grains grow to 2 and 3×4 pixels as they age, as in Immersive Storms. Ambient wind
particles are unchanged.

## Cull Leaves module (needs Cull Leaves 4.1.2; 26.3, 26.2, 26.1.2)

When a resource pack asks for it (`forceHideInnerLeaves`, set by Better Leaves and Mizuno's leaves), Cull
Leaves skips every leaf block that is covered on all six sides by leaves or full blocks. It checks this for
each leaf block whenever a chunk section is rebuilt, and each check copied the list of directions and made a
new position object for every neighbour: seven short-lived objects per leaf block, so up to 28,672 for a
section full of leaves, which the garbage collector has to clear away later.

The module replaces that one method with the same check, using one direction list and one reusable
position per rebuild thread, so it creates no objects at all. Java can sometimes optimise such objects
away by itself; this does not depend on it. The same leaves are hidden as before. The only difference is
that the face test now gets the neighbour's own position (Cull Leaves passed the leaf's), which matters
only for blocks whose shape depends on where they stand.

## Extreme Sound Muffler module (ESM 4.04 on 26.1.2, 4.05 on 26.2, 4.06 on 26.3, 4.07 and 4.08 on 26.4)

Extreme Sound Muffler builds its All list once, from the game's sound registry. Sounds that only a resource pack
defines in its `sounds.json` (the Vanilla Finest Atmosphere pack's sandstorm winds, for example) are not in that
registry, so they were missing from the list and only showed up under Recent once they had played. Muffling them
worked all along, because ESM matches a playing sound by its id.

Before ESM builds its list, the module adds every sound the game knows from its resource packs that is not in the
registry. It looks again only when the set of sounds has changed (resource packs switched or reloaded). A sound of
a pack that was switched off stays in the list until the game restarts, as ESM's own entries do. The module waits
until ESM has filled its list on joining a world, so ESM's own filling is not stopped. ESM's list
(`Constants.ALL_SOUNDS_CACHE`) is reached by name; the hook is `MufflerScreen.addSoundListButtons`, in the
non-required configuration.

## Skyboxify module (needs Skyboxify 3.4; 26.3)

With a shader pack on, Skyboxify's sky layers (OptiFine-format skyboxes from resource packs, such as Esperial End
Sky) were not drawn by the shader pack. Skyboxify tells Iris that its sky pipelines belong to the pack's textured
sky program, but it fetches the compiled pipeline while the sky is extracted and keeps it until it draws. Iris
swaps a pipeline for the pack's program at that request, and only while the level is being drawn, which is later.
So Skyboxify always got its own plain shader, and its layers went into the shader pack's colour buffer as they
are: not converted to the pack's light values, without the pack's skybox settings, and unknown to the pack as
sky layers.

Seen with Mellow and Esperial End Sky: the End sky was about three times as bright as without a shader. On two
screenshots of the same view, the colours with the shader equal the colours without it put through Mellow's
exposure and tonemap (18 channel values, each within 6 of 255).

The module remembers which pipeline each compiled pipeline was made from, and when Skyboxify sets the compiled
pipeline for drawing, it asks the game again. With a shader pack the answer is then the pack's program; without
one it is the same object as before. The log says "Skyboxify module: sky layers are drawn with the shader
pack's program" the first time that happens. Not yet tested in game.

## Picture-in-picture depth fix (26.2, Iris 1.11.2)

With a shader pack selected, Iris 1.11.2 switches Minecraft 26.2's reversed depth back to the classic one
everywhere, also while the menus draw their small pictures. Those pictures (Skin Shuffle's player on the
title screen, the player in the inventory, other entity previews) then came out inside out: the faces
furthest away covered the near ones, so the player showed the back of its head and the inside of its back.
It started after a restart with a shader pack selected and went away when the shader pack was switched off.
Iris 1.11.4 and newer only switch while the world is drawn; 26.2 keeps 1.11.2 for Voxy 0.2.19. While such a
picture is drawn, the module answers Iris' "is a pack in use" check with "no", so the picture keeps the game's
own depth from start to end. Key `iris.pipdepth=1.11.2`.

## Polytone module (26.2, 26.1.2)

When you leave a world, Polytone frees the textures of its coloured light volume from Fabric's disconnect
event. Leaving a single player world fires that event on the network thread, so the first texture delete
stopped with "Rendersystem called from wrong thread" (logged by ViaFabricPlus as "An exception occurred
while handling a packet"): the texture was not freed, and the disconnect listeners after Polytone's were
skipped. The module hands such a call to the game's main thread, where Polytone does the same cleanup a
moment later. Calls that already come on the main thread are left alone. Key `polytone=*`.

26.1.2 only: Polytone 26.1.2-6.9.4 adds its coloured light code to every vertex shader that reads the
lightmap, also to other mods' shaders, and that code imports the game's Globals block. MaLiLib 0.28.13 declares
`UseRgss`, one of Globals' members, in its own block in `legacy_terrain`, so that program no longer links and the
resource reload fails ("Failed to load required shader programs"). The module skips other mods' shaders that do
not import Globals themselves, the same check Polytone 26.2-6.11.0 has. The game's own shaders are patched as
before.

## Skin Shuffle module (26.4: Skin Shuffle 2.16; 26.3: 2.14 and 2.15; 26.2: 2.13, 2.15 and 2.16; 26.1.2: 2.11; 1.21.11: 2.10)

With Entity Model Features and a resource pack that animates the player model, the player in Skin
Shuffle's preview (title screen, pause menu, its own screens) looked straight ahead instead of following
the mouse. Skin Shuffle draws the preview from a hand-filled player state, without an entity; Entity Model
Features only knows the head angles of states made from an entity and gave the pack's animation 0 for
"head_yaw" and "head_pitch". The module answers those two from the preview's own state while such a
preview is drawn. Such a preview also has nowhere to keep an animation's variables between frames, so
animations that ease values in by the frame's length, or move with the entity's age, came out a little
different every frame and the model shivered; for these previews the frame length and the age are held at
fixed values (so the preview does not breathe). Nothing changes for entities in the world or in the
inventory. Skin Shuffle 2.15 does this itself (head angles, age, frame length, and it also keeps the
animation's variables), so with 2.15 this part stays off: it has its own key, `skinshuffle.preview`, which
only lists the versions before 2.15.

Skin Shuffle's own preview clock ran faster the higher the frame rate: about 1.5 times too fast at 60 frames per
second, 6 times at 240. The places that read it get a real-time clock instead (own key, `skinshuffle.clock`; Skin
Shuffle 2.16, 2.15, 2.11 and 2.10). With 2.15 and 2.16 that sets the speed of a resource pack's breathing and of the
arm sway; before 2.15 the pack's animation is held still as described above, so there it is the game's own arm sway.
The colour change of the "Loading" text follows it in all of them.

On the title screen, Skin Shuffle's button (and the preview standing on it) is moved onto the same line as
the bottom row of buttons (Options, Quit Game). Skin Shuffle puts it where that row normally is; in the
packs the row sits lower because of the row of icon buttons above it. The player of the button preview
(title screen and pause menu) stands 8 pixels lower, so its feet are level with the bottom edge of the
row of buttons above. Up to 2.14 the button draws the preview, so the preview moves with it. In 2.15 the
preview is a widget of its own, placed relative to where the button was first put; the module moves it by
the same amount as the button and draws its player 8 pixels lower in the same way.

Skin Shuffle's nine quick-change keys ("Preset Keybind 1" to "9") only work for skins that were given a
number on their edit screen, and new skins get none. The module numbers the first nine skins 1 to 9 in the
order of Skin Shuffle's list, every time Skin Shuffle saves or loads the list, so the keys follow the list
when skins are added, deleted or moved. Skins after the ninth have no number. On a skin's edit screen the key button
is greyed out and only shows the key; its tooltip says that the number follows the skin's place in the list.

The four jars do the same. The places the module hooks into exist in all four Skin Shuffle versions (checked in
the jars; in 2.13 and 2.11 that code is the same as in 2.14). In 2.15.1 (26.3 and 26.2 builds) the key button
and the save and load methods the key numbering uses are unchanged; the preview widget was checked in both
builds. 2.16.0 (26.2 and 26.4 builds) leaves those classes as they were in 2.15.1; on 26.4 the game's
`CycleButton$Builder.create` takes an `AbstractCycleButton$OnValueChange`, so the key button hook names both
forms and matches the one the game has. On 26.1.2 and 1.21.11 the game's own method the
preview is watched through has one argument less; on 1.21.11 the title screen is drawn by `render`, and the
hooks inside Skin Shuffle's code are written with the game's intermediary names. Tested in game on 26.3 with
2.14 only; 2.15 is checked in the jars, not yet in game.

## Weather module (26.3, 26.2, 26.1.2, 1.21.11)

Weather Effect Radius (Video Settings, also on Sodium's page) goes up to **15** instead of Minecraft's 10.
Minecraft's weather renderer keeps its column sizes in a 32 × 32 table around the player, which covers a
radius of 15 without any other change; options.txt accepts values up to 15. Sodium 0.9.3+ (26.3) takes its
slider range from Minecraft's option; Sodium 0.9.1 (26.2, 26.1.2) and 0.8.12 (1.21.11) have their own
range, which is raised too (only those versions, `sodium.weather`). 1.21.1 has no such option.

## Files

| File | Minecraft | Modules |
|---|---|---|
| `vanilla-finest-fixes-*+mc26.4.jar` | 26.4 | Iris (with glint fix), Better Clouds, Voxy, Elytra Contrails, Touch'n Motion, Not Enough Animations, ImageIO, Button focus, Next music track, LambDynamicLights, Shader particles, Enchanted's Sodium Options, Immersive Storms, Skin Shuffle, Cull Leaves, Extreme Sound Muffler, Weather, Atmospherics mist lock, AsyncParticles with shaders (the 26.3 modules without Atmospherics' transparency pipelines and Skyboxify) |
| `vanilla-finest-fixes-*+mc26.3.jar` | 26.3 | Iris (with glint fix), Better Clouds, Voxy, Elytra Contrails, Touch'n Motion, Not Enough Animations, Atmospherics, ImageIO, Button focus, Next music track, LambDynamicLights, Shader particles, Enchanted's Sodium Options, Immersive Storms, Skin Shuffle, Cull Leaves, Skyboxify, Extreme Sound Muffler, Weather, Sodium quad getter names |
| `vanilla-finest-fixes-*+mc26.2.jar` | 26.2 | Iris, Better Clouds, Voxy, Elytra Contrails, Touch'n Motion, Not Enough Animations, ImageIO, Button focus, Next music track, LambDynamicLights, Shader particles, Enchanted's Sodium Options, Immersive Storms, Head Browser, Skin Shuffle, Cull Leaves, Extreme Sound Muffler, Weather |
| `vanilla-finest-fixes-*+mc26.1.2.jar` | 26.1.2 | Iris, Better Clouds, Elytra Contrails, Touch'n Motion, Not Enough Animations, ImageIO, Button focus, Next music track, LambDynamicLights, Shader particles, Enchanted's Sodium Options, Immersive Storms, Head Browser, Skin Shuffle, Cull Leaves, Extreme Sound Muffler, Weather |
| `vanilla-finest-fixes-*+mc1.21.11.jar` | 1.21.11 | Iris, Better Clouds, Elytra Contrails, Touch'n Motion, Not Enough Animations, ImageIO, Button focus, Next music track, LambDynamicLights, Enchanted's Sodium Options, Head Browser, Skin Shuffle, Weather |
| `vanilla-finest-fixes-*+mc1.21.1.jar` | 1.21, 1.21.1 | Iris, Better Clouds, Elytra Contrails (player trails), Touch'n Motion, Not Enough Animations, ImageIO, Button focus, Next music track, LambDynamicLights |

The mod declares that it provides `better-clouds-toggle`, `iris-glint-fix`,
`voxy-disabler-on-vulkan` and `particle-transparency-fix` (as far as that version contains them), so Fabric refuses to load it
together with the old separate mods.

## How it works

- Iris, Better Clouds and Voxy are not compiled against or bundled. Better Clouds and Iris are
  reached by name at run time; the Iris and Voxy mixins are only applied when that mod is installed
  (`MixinPlugin` with `ModuleCheck`: mixins in `mixin.iris` need Iris, `mixin.voxy` Voxy,
  `mixin.elytratrails` Elytra Contrails, `mixin.touchnmotion` Touch'n Motion, `mixin.atmospherics`
  Atmospherics, `mixin.eso` Enchanted's Sodium Options, `mixin.headbrowser` Head Browser,
  and `mixin.betterclouds` Better Clouds (26.2 only; these two targeted by
  class name), each in a listed version). Elytra Contrails and
  Enchanted's Sodium Options are only needed at compile time (`compileOnly`, from Modrinth's Maven);
  Touch'n Motion is targeted by class name.
- Elytra Contrails: `TrailSkip` (src/) is shared by every version; the full mixin, the player
  model skip and `FirstPersonSnap` are in `modules/elytratrails-model/` (1.21.11 and 26.x), and 1.21.1
  has a smaller mixin in `platform/mc1.21.1/`. `FirstPersonSnapMixin` (non-required configuration) has
  three forms, because the wing query's signature differs: `modules/elytratrails-1.6/` (Elytra
  Contrails 1.6.x: 26.2, 26.3, 26.4), `platform/mc26.1.2/` (1.5.1) and `platform/mc1.21.11/` (1.4.9).
- Transparency: `OptionInstance.set` is watched for Iris' change (only counted while shaders are
  enabled). At the start of the next renderer reload without shaders (`LevelExtractor` on 26.2+,
  `LevelRenderer` before), the option is set back directly, so there's no second reload, and
  `options.txt` is saved.
- Voxy: Voxy wraps Minecraft's GPU device creation and refuses Vulkan. This wraps the same call one
  layer further out (priority 2000), creates the Vulkan device after Voxy's refusal and skips
  `VoxyClient.initVoxyClient()` on Vulkan. Real Vulkan failures are passed on, so Minecraft's normal
  fallback still works.
- Voxy shader uniforms: `IrisShaderPatch.getUniformList()` is captured when Voxy builds the uniform
  block; `IrisVoxyRenderPipelineData.opaqueFragPatch()` / `translucentFragPatch()` get the missing
  declarations in front (`MissingUniforms`). Both mixins are in the non-required configuration
  (`vanilla-finest-fixes.optional.mixins.json`), so a problem there only logs an error.
- Extreme Sound Muffler: `MufflerScreen.addSoundListButtons` gets a call at its start (targeted by class name, in
  the non-required configuration); `PackSounds` in `platform/mc26/` reads ESM's list by reflection.
- Cull Leaves: `CullLeavesClient.shouldHideBlock` is replaced (`@Overwrite`, targeted by class name, in
  the non-required configuration); the check itself is `InnerLeaves` in `platform/mc26/`.

## Building

GitHub Actions: *Build* builds every jar; *Release* builds them and publishes a release with the
version's `CHANGELOG.md` section as notes. Locally (Java 25 and 21):

```
./gradlew build -Pmc=26.3        # or 26.4, 26.2, 26.1.2 -> build/libs
./gradlew -p mc1.21.11 build     # -> mc1.21.11/build/libs
./gradlew -p mc1.21.1 build      # -> mc1.21.1/build/libs
```

Client-side only. Settings (only the Iris module keeps one) are in `config/vanilla-finest-fixes.properties`.

## Source and licence

Vanilla Finest Fixes is made for the Vanilla Finest modpacks and ships inside them; it is not published
on its own. The source is public so that players, modpack reviewers and the authors of the mods it works
with can see exactly what it changes in their mods.

It is **not open source**: all rights reserved, see [LICENSE](LICENSE). Please don't copy the code into
other projects or include the mod in other modpacks without asking. Bug reports and questions are
welcome as issues, for example when a fix gets in the way of a mod's own update.
