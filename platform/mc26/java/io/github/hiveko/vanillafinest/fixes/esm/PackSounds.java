package io.github.hiveko.vanillafinest.fixes.esm;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Set;

/**
 * Sounds that only a resource pack defines (in its sounds.json, such as the Atmosphere pack's
 * {@code vf_atmosphere:sandstorm.soft_wind}) for Extreme Sound Muffler's "All" list. ESM fills that list once, from
 * the game's sound registry ({@code Constants.cacheAllSounds}), and a resource pack cannot add to the registry, so
 * such sounds only showed up in the "Recent" list after they had played. Muffling them already worked: ESM matches
 * a playing sound by its id, wherever it is defined.
 *
 * <p>Called before ESM builds its list ({@link io.github.hiveko.vanillafinest.fixes.mixin.esm.MufflerScreenMixin});
 * recheck both sets because reloads can replace sounds without changing the count. Sounds of a
 * pack that was switched off stay in the list until the game is restarted, as ESM's own list does. ESM's list is
 * reached by name ({@code Constants.ALL_SOUNDS_CACHE}, a public set of ids), nothing is compiled against ESM.
 */
public final class PackSounds {
    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");
    private static final String CONSTANTS = "com.leobeliik.extremesoundmuffler.Constants";

    private static boolean failed;

    private PackSounds() {
    }

    /** Adds the sounds that only resource packs define to ESM's "All" list. */
    public static void addToList() {
        if (failed) return;
        try {
            Collection<Identifier> available = Minecraft.getInstance().getSoundManager().getAvailableSounds();
            Set<String> list = esmList();
            int added = merge(available, list, BuiltInRegistries.SOUND_EVENT::containsKey);
            if (added > 0) {
                LOGGER.info("Extreme Sound Muffler module: {} sounds from resource packs added to the All list", added);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            LOGGER.warn("Extreme Sound Muffler module: resource pack sounds stay out of the All list ({})", e.toString());
        }
    }

    static <T> int merge(Collection<T> available, Set<String> list, java.util.function.Predicate<T> registered) {
        // Adding first would prevent ESM from filling its own list on world join.
        if (list.isEmpty()) return 0;
        int added = 0;
        for (T id : available) {
            if (!registered.test(id) && list.add(id.toString())) added++;
        }
        return added;
    }

    @SuppressWarnings("unchecked")
    private static Set<String> esmList() throws ReflectiveOperationException {
        Class<?> constants = Class.forName(CONSTANTS, false, PackSounds.class.getClassLoader());
        return (Set<String>) constants.getField("ALL_SOUNDS_CACHE").get(null);
    }
}
