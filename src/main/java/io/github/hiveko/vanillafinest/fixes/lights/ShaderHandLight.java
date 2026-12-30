package io.github.hiveko.vanillafinest.fixes.lights;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Switches LambDynamicLights' "First-Person" light source off while an Iris shader pack is in use, and back on
 * when the shader pack is switched off. Shader packs light up what the player holds by themselves, and with
 * both on a held torch lights the surroundings twice; LambDynamicLights' own tooltip recommends switching the
 * option off with such shaders. This does it by itself, so no key is needed for it.
 *
 * <p>Only the first-person light is touched; dropped items, other players and entities keep their dynamic
 * light. The option is the one on LambDynamicLights' settings screen, changed through its own setter, so
 * LambDynamicLights saves it and drops the player's light at once.
 *
 * <p>The module remembers that it switched the option off ({@value #OURS_KEY} in the settings file, so also
 * across a restart) and only switches back on what it switched off itself: an option the player had off stays
 * off. While a shader pack is in use the option is kept off. {@value #ENABLED_KEY}=false in
 * config/modpack-patches.properties leaves LambDynamicLights alone.
 *
 * <p>Nothing is compiled against LambDynamicLights or Iris: both are reached by name at run time
 * ({@code LambDynLights.get().config.getSelfLightSource()} with its {@code get()} and {@code set(..)};
 * {@code IrisApi.getInstance().isShaderPackInUse()}). If anything is missing, the module turns itself off.
 */
public final class ShaderHandLight {
    /** Hand-editable: "false" switches this module off. Read again when the file changes. */
    public static final String ENABLED_KEY = "lambdynlights.first_person_follows_shaders";
    /** "true" while this module has the first-person light switched off for a shader pack. */
    public static final String OURS_KEY = "lambdynlights.first_person_off_for_shaders";
    private static final int CHECK_INTERVAL_TICKS = 10;
    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");

    private static boolean disabled;
    private static int ticks;

    // resolved on first use
    private static Method lambGet, selfLightSource, entryGet, entrySet;
    private static Field lambConfig;
    private static Object irisApi;
    private static Method packInUse;

    private ShaderHandLight() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Resolve and use the optional APIs on the same thread that owns the light setting.
            if (client.isSameThread()) tick();
        });
    }

    private static void tick() {
        if (disabled || ++ticks % CHECK_INTERVAL_TICKS != 0) return;
        try {
            if (!"true".equalsIgnoreCase(FixesSettings.get(ENABLED_KEY, "true").trim())) return;
            resolve();
            Object entry = selfLightSource.invoke(lambConfig.get(lambGet.invoke(null)));
            boolean on = Boolean.TRUE.equals(entryGet.invoke(entry));
            boolean shaders = Boolean.TRUE.equals(packInUse.invoke(irisApi));
            if (!sync(shaders, on, value -> entrySet.invoke(entry, value))) {
                disabled = true;
                LOGGER.warn("Pausing first-person light switching until restart because the restoration flag could not be saved");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            LOGGER.warn("LambDynamicLights module turned itself off: its first-person light option or Iris' shader "
                    + "pack state could not be reached ({})", e.toString());
        }
    }

    @FunctionalInterface
    interface LightSetter {
        void set(boolean value) throws ReflectiveOperationException;
    }

    static boolean sync(boolean shaders, boolean on, LightSetter light) throws ReflectiveOperationException {
        boolean ours = "true".equalsIgnoreCase(FixesSettings.get(OURS_KEY, "false").trim());
        if (shaders && on) {
            // LambDynamicLights persists its own setting. Record ownership before changing it.
            if (!ours && !FixesSettings.trySet(OURS_KEY, "true")) return false;
            light.set(false);
            LOGGER.info("LambDynamicLights: first-person light switched off while a shader pack is in use");
        } else if (!shaders && ours) {
            if (!on) {
                light.set(true);
                LOGGER.info("LambDynamicLights: first-person light switched back on (no shader pack in use)");
            }
            return FixesSettings.trySet(OURS_KEY, "false");
        }
        return true;
    }

    private static void resolve() throws ReflectiveOperationException {
        if (packInUse != null) return;
        ClassLoader loader = ShaderHandLight.class.getClassLoader();
        Class<?> lamb = Class.forName("dev.lambdaurora.lambdynlights.LambDynLights", true, loader);
        lambGet = lamb.getMethod("get");
        lambConfig = lamb.getField("config");
        selfLightSource = lambConfig.getType().getMethod("getSelfLightSource");
        Class<?> entryType = selfLightSource.getReturnType();
        entryGet = entryType.getMethod("get");
        entrySet = entryType.getMethod("set", Object.class);
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true, loader);
        irisApi = api.getMethod("getInstance").invoke(null);
        packInUse = api.getMethod("isShaderPackInUse");
    }
}
