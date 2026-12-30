# Contrails player tests

The original players.2 trial targeted 26.3. The flight review patch carries the compatible
parts forward to the versions in the table below. All experiments start off. The selector
runs once during mixin setup. Unsupported trials fall back to baseline.

| Minecraft | Contrails | Trials |
| --- | --- | --- |
| 1.21.1 | 1.4.7.5 | settings |
| 1.21.11 | 1.4.9 | settings |
| 26.1.2 | 1.5.1 | settings, snap |
| 26.2 | 1.6.9 | settings, snap, flight, extract, emitters |
| 26.3 | 1.6.11, 1.6.12 | all six |
| 26.4, 26.4.1 | 1.6.11 through 1.6.13 | all six |

With Essential and the EMF compatibility addon installed, the versions marked
“all six” keep all trials available. Select one at a time. Earlier Contrails versions
skip the player experiments and their counters with that combination.
The normal first-person, unfolding and world-entry hooks retain their version
and settings checks. The wing trial checks Essential 1.5.3 and its injected
snapshot API once and logs a fallback for other versions. The first local
query also prepares ETF and attachment lookups. A grounded world-entry query
can do this before takeoff when the player has an elytra.
The upstream registry and distance experiments remain separate.

## Historical 26.3 baseline
The installed 26.3 Creative Fixes jar matched the 1.1.0 GitHub asset at the time
of inspection. Its SHA-256 was
`40ffd34a9b39f372e583da67b57dbfaacdbc7698aa12da0a8782d4110bee76c9`.
That jar lacks the 26.3 CBBG warm-up in the newer source. The new commit prepares
the regular translucent trail and up to 17 float variants including the trail
when supported. It only starts additional lookups within a soft 180 ms budget.
It skips shader packs and checks the stock CBBG version. A single driver call
can exceed that budget. This is separate from ongoing player sampling.

Use the backed-up release for a separate comparison of overall performance.
For the six trials use **baseline on the same test jar** with no VM flags.
Keep pipeline warm-up unchanged across the series. Capture startup and first
takeoff separately from sustained flight.

## One switch per launch

In Vanilla Finest 26.3-v7.1-Creative open `config/contrails-test.txt` with
Minecraft closed. Keep one word in the file. Start with `baseline` to leave all
six experiments off. Then use one row at a time. Fully quit and relaunch
Minecraft for each change. A world or resource reload won't change mixins.
A missing or invalid file uses baseline. Check the launcher console for
`Contrails player test =` and make sure stats and JVM override are both false.

For each launch, load the same save and warm up with one unmeasured lap.
Capture 20 seconds walking and 40 seconds on the same third-person flight
with takeoff, turns and landing. Use the same starting point and camera.
Compare each section separately. Repeat any promising result at least three
times with alternating baseline and trial launches. Run the visual checks
in the last column separately, outside the timed route. For timing, use
the same recording tools in every run. Compare frame times with CapFrameX.
Use separate Java and GPU traces to investigate differences.

The VM arguments below are optional alternatives. Any explicitly set trial
argument overrides the file, including a false value. Do not mix the two
methods during individual tests.

| File value | Trial | Optional VM argument | What to check |
| --- | --- | --- | --- |
| `flight` | Grounded players | `-Dvf.players.flight=true` | Walking, takeoff, landing and a crowded area. In uninterrupted solo flight there should be little to save. |
| `settings` | Settings | `-Dvf.players.settings=true` | Compare allocations on the same flight. Change settings, change another player's settings, reconnect and check replay overrides. |
| `snap` | Snap frames | `-Dvf.players.snap=true` | Fly in third person well above 20 FPS, then in first person. Compare turns, twirls, trail width and endpoints. Repeat with always-snap off. |
| `extract` | Shared extraction | `-Dvf.players.extract=true` | Test regular and slim skins, matching and mismatched renderers, armor, glint and active body emitters. Confirm the shared-state count is positive for a matching case. |
| `emitters` | EMF detection | `-Dvf.players.emitters=true` | Compare a plain model with an animated body emitter. Swap variants, change equipment and reload resources in flight. Record body draws as well as tree hits. |
| `wing` | Local player state | `-Dvf.players.wing=true` | Use the same skin, armor and rockets in both views. Check the log for the first successful reuse. |

## Comparing wing with baseline

This local players.2 test uses `wing` alone. It can reuse Minecraft's local
player state for the wing lookup. The older `extract` can reuse a wing state
for a body lookup. If both JVM switches are set, wing takes precedence.
The log message `Contrails reused local player state for wing submission`
appears once after the first successful reuse. A preset name alone does
not establish that a flight used the optimization.

Warm up, then repeat the same route in third person and first person.
Bring enough rockets to avoid opening a menu or changing game mode.
Repeat on the same jar with `baseline` and alternate camera order.
Compare the same view across launches. Keep the 110 FPS cap, VSync,
EMF and ETF builds, shader choice and recording tools the same as the
control. Check trail ends, turns, wing motion, armor, glint and landing.

For a diagnostic run, add `-Dvf.players.stats=true` to the baseline or trial.
The log reports player passes that record points, snap passes, wing and body
extractions, early rejections, settings hits and misses, skipped speed records,
shared states and fallbacks, empty or searched trees, wing reuse and wing fallback. The interval is
roughly ten seconds while the pass runs. Wing counts include the warm-up
probe. The counters record calls, not elapsed CPU time. Remove the stats flag
for timing runs. Zero hits mean that scene did not exercise the change.

## Expected behaviour and limits

- The flight check keeps Contrails' original stop action and leaves excluded
  remote players to its server and replay checks. Speed, twirl and disabled
  trail checks still apply to flyers.
- Settings reuse is keyed by the immutable PlayerConfig instance selected by
  Contrails on each call. The resolver in the inspected jar reads that record
  alone. The per-thread cache clears at 128 entries.
- Snap frames still run the existing endpoint and model checks. Only the speed
  record and appending body emitters to a temporary list are skipped on frames
  that never consume them. The real point path and recording rate stay intact.
- Shared extraction reuses the AvatarRenderState once for an exact match of
  sampler, player, renderer and partial tick within the same pass. Body
  finalization and a separate submission including armor remain necessary.
  Replay, CPM, nested passes, nonstandard player or renderer classes and
  mismatches take the original route. Other mods can modify the standard
  render state in place. Check this trial carefully in the full pack.
- Wing reuse is single-use within one world extraction. It requires the
  same local player, camera entity, world, renderer and partial tick.
  Contrails chooses its extraction renderer from a blank slim avatar.
  Both slim and wide skins can use the trial when the captured renderer
  matches the finished avatar. The blank and finished renderers must both
  be standard avatar renderers.
  Nested views, replay, CPM and other players also keep the original path.
  The trail submission gets a shallow avatar copy, a fresh ETF context,
  its own shadow list and separate attachment maps. Nested values such as
  item states remain shared. Check mods that write to them during submission.
  Contrails still submits the model and computes the wing tips each time.
- The EMF trial bypasses Fixes' five-second negative timer. It checks named
  trees at player root registration and on demand. A cached empty tree is
  revalidated against live children and identities. Changed, populated or
  very deep trees defer to Contrails. Its own variant cache still applies.
  The trial can run **more** body draws than the timer. Verify emitter
  responsiveness and cost separately. The test should catch a new emitter
  sooner, but cannot guarantee that Contrails or EMF detects every change.
- With all trials off, the existing five-second timer may rarely call the
  body path during plain-model flight. For a secondary comparison with more
  body calls, compare emitters alone with emitters plus extract. Keep this
  pair separate from the single-switch tests.

## Measurement and acceptance

Keep the same game, world, player equipment, view, FPS cap, shader state,
AsyncParticles settings, 20 sample limit, EMF support and camera fade.
Leave extended EMF support off for the player tests. Alternate control and
trial on a warmed route at least three times. Compare Java allocation and CPU
samples, plus separate median, p95 and p99 frame times. Inspect shader-off
and shader-on runs separately. Do not mix startup costs with the warmed route.

Check the same camera path with visible trails and in first person, other
players, no EMF, custom wing and body emitters, resource reload, teleports,
world changes and reused player ids. Reject a change on any missing or extra
trail, delayed cleanup, bad position, different visible sample spacing or
animation regression. Check Contrails absent and 1.6.10 as negative controls.

## Historical checks of the earlier 26.3 players.2 jar

Fabric Loader 0.20.1 loaded the target classes using 151 Creative jars,
including Contrails 1.6.11, AsyncParticles 26.3.2.4, EMF 3.3.17 and ETF
7.2.11. The baseline, six individual trials, invalid preset, wing counters,
JVM override and wing plus extract conflict checks passed. The wing audit
loaded 39 active target references in 31 classes. The loader still reports
an invalid reference map next to the Plane Advancements warning.

A separate check cloned a transformed avatar, checked map and shadow list
isolation, rejected an unknown map type and resolved the ETF initializer.
The original 8,637 standalone checks and 29 wing checks passed. No world
was opened. Confirm live reuse, appearance and frame times in game.

## Standalone logic checks

On JDK 25 compile PlayerTests.java and WingFrameTests.java with
PlayerRules.java, EmptyModels.java and WingFrame.java from the matching
packages in src/main/java, modules/elytratrails-1.6/java and modules/elytratrails-wing/java respectively. Run both test classes in the
io.github.hiveko.vanillafinest.fixes.elytratrails.players package.
