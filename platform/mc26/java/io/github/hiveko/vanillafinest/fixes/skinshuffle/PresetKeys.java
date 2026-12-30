package io.github.hiveko.vanillafinest.fixes.skinshuffle;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import io.github.hiveko.vanillafinest.fixes.VanillaFinestFixes;

/**
 * Gives Skin Shuffle's first nine skins (presets) the quick-change keys 1 to 9 in the order they stand in
 * the list: the first skin answers the "Preset Keybind 1" key, the second "Preset Keybind 2", and so on.
 * Skins after the ninth have no key. Skin Shuffle itself leaves every new skin without a key, so the keys
 * did nothing until each skin was given one by hand on its edit screen.
 *
 * <p>The numbers are set again whenever Skin Shuffle saves its list (after a skin is added, deleted, moved
 * or edited) and after it loads the list, so they always follow the order on the Kinézetek screen. A number
 * chosen by hand on the edit screen is replaced by the skin's place in the list.
 *
 * <p>Skin Shuffle is reached by reflection, so the Fixes mod does not need it to compile; if its code
 * changes, nothing happens (logged once).
 */
public final class PresetKeys {
    private static final String MANAGER = "dev.imb11.skinshuffle.client.config.SkinPresetManager";
    private static final String PRESET = "dev.imb11.skinshuffle.client.preset.SkinPreset";
    private static final int KEYS = 9;
    /** No key: the game's own "unknown" key (0 on 26.3 and later, where -1 makes KeyMapping.setAll crash). */
    private static final int NONE = InputConstants.UNKNOWN.getValue();

    private static boolean ready;
    private static boolean failed;
    private static Method loadedPresets;
    private static Method savePresets;
    private static Field loadingLock;
    private static Method getId;
    private static Method setId;

    private PresetKeys() {
    }

    /** Numbers the skins by their place in the list; returns whether a number changed. */
    public static boolean number() {
        if (!init()) return false;
        try {
            List<?> presets = (List<?>) loadedPresets.invoke(null);
            boolean changed = false;
            for (int i = 0; i < presets.size(); i++) {
                Object preset = presets.get(i);
                if (preset == null) continue;
                int want = i < KEYS ? i + 1 : NONE;
                if ((int) getId.invoke(preset) != want) {
                    setId.invoke(preset, want);
                    changed = true;
                }
            }
            return changed;
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
            return false;
        }
    }

    /** After the list was loaded: numbers it and saves it when a number changed. */
    public static void numberAndSave() {
        if (!init()) return;
        try {
            if (loadingLock != null && loadingLock.getBoolean(null)) return;
            if (number()) savePresets.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
        }
    }

    /** The quick-change number of the skin an edit screen part works on (its {@code SkinPreset} field); -1 if unknown. */
    public static int idOf(Object owner) {
        if (!init()) return NONE;
        try {
            for (Class<?> c = owner.getClass(); c != null; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (!f.getType().getName().equals(PRESET)) continue;
                    f.setAccessible(true);
                    Object preset = f.get(owner);
                    return preset == null ? NONE : (int) getId.invoke(preset);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
        }
        return NONE;
    }

    /**
     * The text of the key button on the skin edit screen: Skin Shuffle's "Quick-change key" heading and the
     * key that switches to skin number {@code id} ("Quick-change key: Ctrl + 2"), or "None".
     */
    public static Component buttonText(int id) {
        Component key = id >= 1 && id <= KEYS ? keyName("key.skinshuffle.preset_" + id) : null;
        if (key == null) key = Component.translatable("skinshuffle.edit.customize.keybind_id.none");
        return Component.translatable("skinshuffle.edit.customize.keybind_id").append(": ").append(key);
    }

    /**
     * A key binding's keys, short: with Multi Key Bindings its modifiers first ("Ctrl + 2"; its own display
     * name would say "Left Control + 2"). Null when there is no such key binding.
     */
    private static Component keyName(String id) {
        KeyMapping mapping = null;
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
            if (k.getName().equals(id)) {
                mapping = k;
                break;
            }
        }
        if (mapping == null) return null;
        if (mapping.isUnbound()) return mapping.getTranslatedKeyMessage();
        List<String> modifiers = modifiers(id);
        if (modifiers.isEmpty()) return mapping.getTranslatedKeyMessage();
        List<String> parts = new ArrayList<>(modifiers);
        parts.add(InputConstants.getKey(mapping.saveString()).getDisplayName().getString());
        return Component.literal(String.join(" + ", parts));
    }

    /** Multi Key Bindings' modifiers for a key binding ("Ctrl", "Alt", "Shift"), by reflection. Empty if unreadable. */
    private static List<String> modifiers(String id) {
        try {
            // Only used when creating the edit button. Keep the optional lookup local to that screen.
            Method getAllModifiers = Class.forName("us.kenny.ModifierManager").getMethod("getAllModifiers");
            if (!(getAllModifiers.invoke(null) instanceof Map<?, ?> map) || !(map.get(id) instanceof Collection<?> keys)) {
                return List.of();
            }
            List<String> out = new ArrayList<>();
            for (Object k : keys) {
                if (!(k instanceof InputConstants.Key key)) continue;
                String name = key.getName();
                String shortName = name.endsWith(".control") ? "Ctrl" : name.endsWith(".alt") ? "Alt"
                        : name.endsWith(".shift") ? "Shift" : key.getDisplayName().getString();
                if (!out.contains(shortName)) out.add(shortName);
            }
            return out;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return List.of();
        }
    }

    private static boolean init() {
        if (ready) return true;
        if (failed) return false;
        try {
            Class<?> manager = Class.forName(MANAGER);
            loadedPresets = manager.getMethod("getLoadedPresets");
            savePresets = manager.getMethod("savePresets");
            try {
                loadingLock = manager.getField("LOADING_LOCK");
            } catch (NoSuchFieldException ignored) {
                loadingLock = null;
            }
            Class<?> preset = Class.forName(PRESET);
            getId = preset.getMethod("getKeybindId");
            setId = preset.getMethod("setKeybindId", int.class);
            ready = true;
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(e);
            return false;
        }
    }

    private static void fail(Throwable e) {
        if (failed) return;
        failed = true;
        ready = false;
        VanillaFinestFixes.LOGGER.warn("Skin Shuffle: quick-change keys not numbered ({})", e.toString());
    }
}
