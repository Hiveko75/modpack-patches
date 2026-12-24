package io.github.hiveko.vanillafinest.fixes.music;

import io.github.hiveko.vanillafinest.fixes.Platform;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;

/**
 * Next music track (always on, every version, needs Fabric API): a key binding that stops the background
 * music playing now and starts a new track straight away, picked by the game from the music that fits the
 * moment (biome, dimension, creative, menu), the same way it picks the next track by itself. Resource packs
 * that change the music lists or their weights (Fair Melodies) apply as usual. From 1.21.11 on, the game's
 * own "Now playing" notice shows the new track when it is switched on.
 *
 * Works while playing (no screen open), like every other key binding. Unbound by default; the packs bind
 * it. Off when Simple Music Control is installed, which has its own key for this.
 *
 * Same idea as Simple Music Control's "Next music track" key by pajic (MIT); written here on its own.
 */
public final class NextTrackKey {
    /** Still under the mod's old name: the game saves the key binding under it, and the translations use it. */
    public static final String KEY = "key.vanilla-finest-fixes.next_music_track";

    private static KeyMapping key;

    private NextTrackKey() {}

    /** Starts the module; false when Fabric API is missing or Simple Music Control is installed. */
    public static boolean init() {
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded("simple_music_control") || !loader.isModLoaded("fabric-api")) {
            return false;
        }
        key = Platform.registerKey(KEY, "vanilla-finest-fixes", "music");
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean pressed = false;
            while (key.consumeClick()) {
                pressed = true;
            }
            if (pressed) {
                next(client);
            }
        });
        return true;
    }

    private static void next(Minecraft client) {
        MusicManager manager = client.getMusicManager();
        manager.stopPlaying();
        Music music = client.getSituationalMusic();
        if (music != null) {
            manager.startPlaying(music);
        }
    }
}
