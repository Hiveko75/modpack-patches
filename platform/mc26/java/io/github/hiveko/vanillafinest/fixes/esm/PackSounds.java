package io.github.hiveko.vanillafinest.fixes.esm;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Set;

/**
 * Sounds that only a resource pack defines (in its sounds.json, such as the Vanilla Finest Atmosphere pack's
 * {@code vf_atmosphere:sandstorm.soft_wind}) for Extreme Sound Muffler's "All" list. ESM fills that list once, from
 * the game's sound registry ({@code Constants.cacheAllSounds}), and a resource pack cannot add to the registry, so
 * such sounds only showed up in the "Recent" list after they had played. Muffling them already worked: ESM matches
 * a playing sound by its id, wherever it is defined.
 *
 * <p>Called before ESM builds its list ({@link io.github.hiveko.vanillafinest.fixes.mixin.esm.MufflerScreenMixin});
 * it looks again only when the game's set of sounds has changed (resource packs switched or reloaded). Sounds of a
 * pack that was switched off stay in the list until the game is restarted, as ESM's own list does. ESM's list is
 * reached by name ({@code Constants.ALL_SOUNDS_CACHE}, a public set of ids), nothing is compiled against ESM.
 */
public final class PackSounds {
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");
    private static final String CONSTANTS = "com.leobeliik.extremesoundmuffler.Constants";

    private static Set<String> esmList;
    private static boolean failed;
    private static SoundManager checkedManager;
    private static int checkedCount = -1;

    private PackSounds() {
    }

    /** Adds the sounds that only resource packs define to ESM's "All" list. */
    public static void addToList() {
        if (failed) return;
        try {
            SoundManager manager = Minecraft.getInstance().getSoundManager();
            Collection<Identifier> available = manager.getAvailableSounds();
            if (manager == checkedManager && available.size() == checkedCount) return;
            Set<String> list = esmList();
            // ESM fills its list when a world is joined, only while it is empty; adding first would stop that
            if (list.isEmpty()) return;
            int added = 0;
            for (Identifier id : available) {
                if (!BuiltInRegistries.SOUND_EVENT.containsKey(id) && list.add(id.toString())) added++;
            }
            checkedManager = manager;
            checkedCount = available.size();
            if (added > 0) {
                LOGGER.info("Extreme Sound Muffler module: {} sounds from resource packs added to the All list", added);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            LOGGER.warn("Extreme Sound Muffler module: resource pack sounds stay out of the All list ({})", e.toString());
        }
    }

    @SuppressWarnings("unchecked")
    private static Set<String> esmList() throws ReflectiveOperationException {
        if (esmList == null) {
            Class<?> constants = Class.forName(CONSTANTS, false, PackSounds.class.getClassLoader());
            esmList = (Set<String>) constants.getField("ALL_SOUNDS_CACHE").get(null);
        }
        return esmList;
    }
}
