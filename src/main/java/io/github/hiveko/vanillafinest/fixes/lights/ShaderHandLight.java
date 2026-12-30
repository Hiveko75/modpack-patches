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
    private static final int CLEAR_RETRY_TICKS = 200;
    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");

    private record Handles(Method lambGet, Field lambConfig, Method selfLightSource, Method entryGet,
                           Method entrySet, Object irisApi, Method packInUse) {
        Light light() throws ReflectiveOperationException {
            Object entry = selfLightSource.invoke(lambConfig.get(lambGet.invoke(null)));
            return new Entry(entry, entryGet, entrySet);
        }
    }

    interface Light {
        boolean isOn() throws ReflectiveOperationException;
        void set(boolean value) throws ReflectiveOperationException;
    }

    private record Entry(Object option, Method getter, Method setter) implements Light {
        @Override public boolean isOn() throws ReflectiveOperationException {
            return Boolean.TRUE.equals(getter.invoke(option));
        }

        @Override public void set(boolean value) throws ReflectiveOperationException {
            setter.invoke(option, value);
        }
    }

    private Handles handles;
    private boolean disabled;
    private boolean clearPending;
    private int ticks;

    ShaderHandLight() {}

    public static void init() {
        var controller = new ShaderHandLight();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.isSameThread()) controller.tick();
        });
    }

    void tick() {
        if (disabled && !clearPending) return;
        if (++ticks % CHECK_INTERVAL_TICKS != 0) return;
        try {
            // A stale marker is not permission to change a later manual choice.
            if (clearPending) {
                if (ticks % CLEAR_RETRY_TICKS == 0) clearOwnership();
                return;
            }
            if (!"true".equalsIgnoreCase(FixesSettings.get(ENABLED_KEY, "true").trim())) return;
            if (handles == null) handles = resolve();
            boolean shaders = Boolean.TRUE.equals(handles.packInUse.invoke(handles.irisApi));
            if (!sync(shaders, handles.light())) {
                disabled = true;
                LOGGER.warn("Pausing first-person light switching until restart because the restoration flag could not be saved");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            LOGGER.warn("LambDynamicLights module turned itself off: its first-person light option or Iris' shader "
                    + "pack state could not be reached ({})", e.toString());
        }
    }

    boolean sync(boolean shaders, Light light) throws ReflectiveOperationException {
        boolean on = light.isOn();
        boolean ours = "true".equalsIgnoreCase(FixesSettings.get(OURS_KEY, "false").trim());
        if (shaders && on) {
            // LambDynamicLights persists its own setting. Record ownership before changing it.
            if (!ours && !FixesSettings.trySet(OURS_KEY, "true")) return false;
            change(light, false);
            LOGGER.info("LambDynamicLights: first-person light switched off while a shader pack is in use");
        } else if (!shaders && ours) {
            if (!on) {
                change(light, true);
                LOGGER.info("LambDynamicLights: first-person light switched back on (no shader pack in use)");
            }
            return clearOwnership();
        }
        return true;
    }

    private void change(Light light, boolean value) throws ReflectiveOperationException {
        try {
            light.set(value);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            // The setter can fail on either side of the change. Keep the marker if still off or unknown.
            try {
                if (light.isOn()) clearOwnership();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unreadable) {
                if (unreadable != failure) failure.addSuppressed(unreadable);
            }
            throw failure;
        }
    }

    private boolean clearOwnership() {
        clearPending = !FixesSettings.trySet(OURS_KEY, "false");
        return !clearPending;
    }

    private static Handles resolve() throws ReflectiveOperationException {
        ClassLoader loader = ShaderHandLight.class.getClassLoader();
        Class<?> lamb = Class.forName("dev.lambdaurora.lambdynlights.LambDynLights", true, loader);
        Field config = lamb.getField("config");
        Method source = config.getType().getMethod("getSelfLightSource");
        Class<?> entry = source.getReturnType();
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true, loader);
        return new Handles(lamb.getMethod("get"), config, source, entry.getMethod("get"),
                entry.getMethod("set", Object.class), api.getMethod("getInstance").invoke(null),
                api.getMethod("isShaderPackInUse"));
    }
}
