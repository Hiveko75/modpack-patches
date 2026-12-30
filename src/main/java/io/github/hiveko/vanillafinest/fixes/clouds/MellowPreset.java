package io.github.hiveko.vanillafinest.fixes.clouds;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Selects a Better Clouds shader preset made for Mellow whenever the active Iris shader pack's
 * file name starts with "Mellow" (any version or fork), and switches back when it doesn't.
 *
 * Under Mellow, Better Clouds' default colours come out wrong, so Mellow gets a preset of its own
 * (values below: Hiveko's, set in game with Better Clouds 1.15.1 on 26.3 and 1.14.4 on 26.2, the same as every
 * pack's preset). The preset ("Mellow (auto)") is created once as a copy of the Default
 * preset and can be tuned in Better Clouds' own settings afterwards; it is never overwritten.
 *
 * Like the toggle key, nothing is compiled against Better Clouds or Iris: both are reached by name
 * at run time, and the preset class is taken from the existing presets so it survives Better
 * Clouds moving it between packages. If anything is missing, the feature turns itself off.
 */
final class MellowPreset {
    static final String KEY = "mellow_auto";
    private static final String TITLE = "Mellow (auto)";
    private static final String PACK_PREFIX = "mellow";
    // Hiveko's values under Mellow 3.5 (26 Nov: Better Clouds 1.15.1 on 26.3, 1.14.4 on 26.2; opacity factor 0.75 on
    // 27 Nov); the same as every pack's preset.
    private static final float GAMMA = 0.05f;
    private static final float DAY_BRIGHTNESS = 1.0f;
    private static final float SATURATION = 2.0f;
    private static final float OPACITY_FACTOR = 0.75f;
    private static final int CHECK_INTERVAL_TICKS = 10;

    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");

    private static boolean disabled;
    private static int ticks;
    /** null until applied once, so the first check always sets the right preset. */
    private static Boolean lastActive;
    /** Better Clouds' settings object the preset was last set on. */
    private static Object lastConfig;
    /**
     * Where the Mellow preset was in Better Clouds' list. Better Clouds sorts the list whenever resources are loaded
     * and keeps only the selected position; 1.15 and later sort "Default" last, so "Mellow (auto)" could slip into
     * the selected place without Mellow running (black clouds: its gamma is made for Mellow).
     */
    private static int lastPosition;
    /** The preset that was selected before switching to the Mellow one. */
    private static Object restorePreset;

    // resolved on first use
    private static Method isInitialized, instance, handler, save;
    private static Field presets, selectedPreset;
    private static Method irisConfig, shadersEnabled, packName;

    private MellowPreset() {}

    // Called only by CloudsToggle's guarded end tick. Keep resolve, selection and restore in one pass.
    static void tick() {
        if (disabled || ++ticks % CHECK_INTERVAL_TICKS != 0) return;
        try {
            resolve();
            if (!(boolean) isInitialized.invoke(null)) return;
            boolean active = mellowActive();
            Object config = instance.invoke(null);
            // Again when Better Clouds has a new settings object (it loads its settings again, with the
            // preset from its file selected), not only when the shader pack changed.
            // The same when it has sorted its preset list, which moves the selection to another preset.
            boolean sorted = config == lastConfig && position(config) != lastPosition;
            if (lastActive != null && lastActive == active && config == lastConfig && !sorted) return;
            if (!apply(config, active, sorted)) return; // presets not there yet: try again at the next check
            lastActive = active;
            lastConfig = config;
            lastPosition = position(config);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            LOGGER.warn("Automatic Mellow cloud preset turned off: Better Clouds or Iris is not compatible", e);
        }
    }

    private static boolean mellowActive() throws ReflectiveOperationException {
        if (irisConfig == null) return false;
        Object config = irisConfig.invoke(null);
        if (config == null || !(boolean) shadersEnabled.invoke(config)) return false;
        Optional<?> name = (Optional<?>) packName.invoke(config);
        return name.isPresent() && name.get().toString().toLowerCase(Locale.ROOT).startsWith(PACK_PREFIX);
    }

    /** The place of the Mellow preset in the list, -1 without one. */
    @SuppressWarnings("unchecked")
    private static int position(Object config) throws ReflectiveOperationException {
        List<Object> list = config == null ? null : (List<Object>) presets.get(config);
        return list == null ? -1 : indexOfKey(list, KEY);
    }

    @SuppressWarnings("unchecked")
    private static boolean apply(Object config, boolean active, boolean sorted) throws ReflectiveOperationException {
        if (config == null) return false;
        List<Object> list = (List<Object>) presets.get(config);
        if (list == null || list.isEmpty()) return false;
        int selected = Math.clamp(selectedPreset.getInt(config), 0, list.size() - 1);
        Object current = list.get(selected);

        if (active) {
            int index = indexOfKey(list, KEY);
            if (index < 0) {
                list.add(createPreset(list));
                index = list.size() - 1;
                save.invoke(handler.invoke(null));
                LOGGER.info("Created Better Clouds preset '{}' for Mellow", TITLE);
            }
            // After a sort the selected place holds a preset nobody chose: keep the one remembered before.
            if (!KEY.equals(key(current)) && !(sorted && restorePreset != null)) restorePreset = current;
            selectedPreset.setInt(config, index);
        } else if (KEY.equals(key(current))) {
            restoreSelection(config, list);
        }
        return true;
    }

    private static void restoreSelection(Object config, List<Object> list) throws ReflectiveOperationException {
        int index = restorePreset != null ? list.indexOf(restorePreset) : -1;
        if (index < 0) index = indexOfKey(list, "default");
        if (index < 0) {
            for (int i = 0; i < list.size(); i++) {
                if (!KEY.equals(key(list.get(i)))) { index = i; break; }
            }
        }
        if (index >= 0) selectedPreset.setInt(config, index);
    }

    /** A copy of the Default preset (or the first one) with the Mellow values above. */
    private static Object createPreset(List<Object> list) throws ReflectiveOperationException {
        int base = indexOfKey(list, "default");
        Object source = list.get(Math.max(base, 0));
        Class<?> type = source.getClass();
        Constructor<?> copy = type.getConstructor(type);
        Object preset = copy.newInstance(source);
        type.getField("key").set(preset, KEY);
        type.getField("title").set(preset, TITLE);
        type.getField("description").set(preset,
                "Selected automatically by Modpack Patches when a Mellow shader pack is active.");
        type.getField("editable").setBoolean(preset, true);
        type.getField("gamma").setFloat(preset, GAMMA);
        type.getField("dayBrightness").setFloat(preset, DAY_BRIGHTNESS);
        type.getField("saturation").setFloat(preset, SATURATION);
        type.getField("opacityFactor").setFloat(preset, OPACITY_FACTOR);
        return preset;
    }

    private static int indexOfKey(List<Object> list, String key) throws ReflectiveOperationException {
        for (int i = 0; i < list.size(); i++) {
            if (key.equals(key(list.get(i)))) return i;
        }
        return -1;
    }

    private static Object key(Object preset) throws ReflectiveOperationException {
        return preset.getClass().getField("key").get(preset);
    }

    private static void resolve() throws ReflectiveOperationException {
        if (presets != null) return;
        ClassLoader loader = MellowPreset.class.getClassLoader();
        Class<?> manager = Class.forName("com.qendolin.betterclouds.config.ConfigManager", true, loader);
        Class<?> config = Class.forName("com.qendolin.betterclouds.config.Config", true, loader);
        Class<?> handlerType = Class.forName("dev.isxander.yacl3.config.v2.api.ConfigClassHandler", true, loader);
        isInitialized = manager.getMethod("isInitialized");
        instance = manager.getMethod("instance");
        handler = manager.getMethod("handler");
        save = handlerType.getMethod("save");
        selectedPreset = config.getField("selectedPreset");

        if (FabricLoader.getInstance().isModLoaded("iris")) {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris", true, loader);
            irisConfig = iris.getMethod("getIrisConfig");
            Class<?> irisConfigType = irisConfig.getReturnType();
            shadersEnabled = irisConfigType.getMethod("areShadersEnabled");
            packName = irisConfigType.getMethod("getShaderPackName");
        }
        presets = config.getField("presets"); // last, so a failure above retries nothing half-resolved
    }
}
