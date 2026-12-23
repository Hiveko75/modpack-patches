# Flight warm-up tests

Use a fresh Minecraft process for each first-flight comparison. Keep the same world,
equipment, camera, shaders, AsyncParticles options and route. Run 60 was a 26.3
Creative observation. Its first 30 seconds had 45 frames above 16.67 ms and the
second flight had none. First use, compilation and chunk work overlapped. Those
numbers cannot tell us how much any one change will save.

## Settings

Fixes uses defaults when config/vanilla-finest-fixes.properties is absent.
Changing a setting through Fixes creates the file. For manual testing, add only
the rows under test to that file. Keep all existing settings. Example for the
More Culling and AsyncParticles groups.

    flight.preload=moreculling,asyncparticles

The default is none. Use one name, a comma-separated list or all. These groups
resolve classes at client startup without requesting static initialization.
They leave particle queues, tick modes, GPU settings and renderers alone.

| Group | Work selected when supported |
| --- | --- |
| vanilla | Item frames, armour stands, equipment, elytra sound, map builder and applicable rendering helpers |
| armorstands | Armor Stands networking and rotate, pose and presets screens |
| contrails | Transformation, wing sampler, Fixes and eligible EMF classes |
| moreculling | Direction table and applicable model submission interface |
| asyncparticles | LambDynLightsCompat only with matching AsyncParticles and LambDynamicLights on 26.x |
| sodium | Mesh and applicable vertex format helpers |
| emf | EMF Compat Core pose helpers with EMF |
| etf | Texture, variant and directory classes |
| motion | Touch'n Motion mount geometry |
| fwa | Available animation renderer and bucket classes |
| footsteps | Presence Footsteps substrate class |

Additional trials default to false and are independent of flight.preload.

    flight.etf_directories=true
    flight.contrails_body=true

ETF looks up base textures, properties and second variants for six common mobs.
These are candidate paths for testing. The trace did not identify every file.
One path is queried per eligible client tick, at most 18 per launch. No work
while paused, flying, under an overlay or outside a world. ETF owns the cache
and its reload behavior. A failure ends this trial for the session.

The body probe follows the existing disposable world entry wing query and needs
that query enabled, an elytra, EMF and Contrails model support. It reads the
same default entity settings as Contrails and discards the result. It never
publishes a trail point or primes the live sampler. It can shift work to world
entry. Check that cost separately. Contrails on 1.21.1 lacks this query.

The shared settings check defaults to a 500 ms interval. Live callers pick up
external changes on their next poll after that interval. Explicit writes reread
the file first. Use -Dvf.settings.pollEveryRead=true for a per-read comparison.
This compares polling frequency only. The new file handling still applies.

## Comparing runs

1. Set config/contrails-test.txt to baseline or leave it absent. Use the same
   Fixes jar throughout. Measure launch, entry and both flights.
2. Start the Java and GPU traces from the main menu. Enter the world, stand for
   10 seconds, fly first person for 60 seconds, land for 10 seconds, then fly
   first person again for 30 seconds. Keep 240 Hz, 230 FPS and VSync on the PC.
3. Compare the first 30 seconds of each flight. Record the worst frame, p99,
   count above 16.67 ms, render-thread class loads, file misses and compilation.
   Compare the startup and entry times as well. Repeat in alternating order.
4. Isolate settings polling, each preload group, the body probe and ETF separately.
   Confirm that the expected work ran in the log. Test resource reload, a world
   change, no elytra, missing optional mods and a second player before combining.
5. For steady flight use the [Contrails tests](../contrails-263/README.md).
   Test first and third person, including a slim skin, takeoff, landing, armour
   trims, custom EMF emitters and animations. Test camera and shader changes.
   Keep the Essential comparison separate. Verify both visible wings and trail
   endpoints with all four combinations of the two Essential wing options.

No new trial changes the shipped switching defaults for AsyncParticles.
Run Split and Sequential, GPU acceleration on and off, and an absent-mod control.
Time the ordinary wing jar separately from diagnostic captures.
