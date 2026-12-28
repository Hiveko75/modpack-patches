package io.github.hiveko.vanillafinest.fixes;

import java.lang.reflect.Method;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import static io.github.hiveko.vanillafinest.fixes.VanillaFinestFixes.LOGGER;

/**
 * Loads classes a flight needs before a world opens (flight.preload, all groups since 27 December 2026; "none"
 * switches it off) and, as an experiment that is off, ETF directory lookups. Run only on the client thread.
 */
final class FlightWarmUp {
    private FlightWarmUp() {}

    static void init() {
        String groups = FixesSettings.get("flight.preload", "all");
        if (!groups.isBlank() && !groups.equals("none"))
            ClientLifecycleEvents.CLIENT_STARTED.register(client -> preload(groups));
        if (Boolean.parseBoolean(FixesSettings.get("flight.etf_directories", "false"))
                && ModuleCheck.matches("entity_texture_features.preload")) {
            Directories directories = new Directories();
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!directories.done() && client.level != null && client.player != null
                        && !Platform.hasOverlay(client) && !client.isPaused()
                        && !client.player.isFallFlying()) directories.next();
            });
        }
    }

    private static void preload(String groups) {
        long start = System.nanoTime();
        var classes = new java.util.ArrayList<String>();
        FlightClasses.select(groups, key -> switch (key) {
            case "emf_compat_core.preload" -> !PatchOwners.core() && ModuleCheck.matches(key);
            case "touch_n_motion" -> !PatchOwners.motion() && ModuleCheck.matches(key);
            default -> ModuleCheck.matches(key);
        }, classes::add);
        int loaded = 0;
        for (String name : classes) {
            try {
                Class.forName(name, false, FlightWarmUp.class.getClassLoader());
                loaded++;
            } catch (ClassNotFoundException | RuntimeException | LinkageError e) {
                LOGGER.warn("Flight preload skipped {}", name, e);
            }
        }
        LOGGER.info("Flight preload [{}] resolved {}/{} classes in {} us", groups, loaded, classes.size(),
                (System.nanoTime() - start) / 1000);
    }

    // ETF owns the result and invalidates it on reload. No resource, level or player is retained.
    private static final class Directories {
        private static final String[] ENTITIES = {
                "creeper/creeper", "skeleton/skeleton", "villager/villager",
                "spider/spider", "enderman/enderman", "zombie/zombie"
        };
        private static final String[] SUFFIXES = {".png", ".properties", "2.png"};
        private static final int COUNT = ENTITIES.length * SUFFIXES.length;
        private Method lookup;
        private int index;
        private long nanos;

        boolean done() { return index >= COUNT; }

        void next() {
            long start = System.nanoTime();
            try {
                String path = "textures/entity/" + ENTITIES[index / SUFFIXES.length] + SUFFIXES[index % SUFFIXES.length];
                Object id = Platform.vanillaTexture(path);
                if (lookup == null) {
                    Class<?> type = Class.forName("traben.entity_texture_features.features.texture_handlers.ETFDirectory",
                            false, FlightWarmUp.class.getClassLoader());
                    lookup = type.getMethod("getDirectoryOf", id.getClass());
                }
                lookup.invoke(null, id);
                nanos += System.nanoTime() - start;
                if (++index == COUNT) LOGGER.info("Flight warm-up ran {} ETF directory lookups in {} us", index, nanos / 1000);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                index = COUNT;
                LOGGER.warn("Stopping optional ETF directory warm-up", e);
            }
        }
    }
}
