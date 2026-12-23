package io.github.hiveko.vanillafinest.fixes.elytratrails;

import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.config.ModConfig;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * First person: leave out the wing query on the frames that record no trail point (Elytra Contrails
 * 1.4.9 and later).
 *
 * <p>With "Always Snap Trail" on, Elytra Contrails builds the flying player's model a second time on
 * every frame to find the wing tips. Only "Max Samples Per Second" of those results become trail
 * points. On the other frames the result is used for one thing: the trail renderer moves the newest
 * end of the trail to the wing tip.
 *
 * <p>In first person that end is not drawn. With "Fade First Person Trail" on, the renderer gives
 * every part of the player's own trail that is younger than "First Person Fade Time" a width of 0,
 * and it draws nothing where the width is 0 at both ends. The moved end changes the shape of the trail
 * between its newest recorded points only (at most back to the third newest, depending on the
 * version). So while those points are all younger than the fade time, the query changes nothing
 * that is drawn, and it is skipped.
 *
 * <p>What stays as it is:
 * <ul>
 *   <li>the frames that record a point: the mod's own query runs, at its own "Max Samples Per
 *       Second", with everything it does (EMF trail spawners, stopping a trail whose emitters are
 *       gone or changed);</li>
 *   <li>third person, other players and other entities: queried on every frame;</li>
 *   <li>a change of camera: the conditions are checked on every frame, with the same test the
 *       mod's renderer uses for the first person fade, so the first frame in third person is
 *       queried again;</li>
 *   <li>the check whether the player's trail is still valid (flying, fast enough): it runs before
 *       the query on every frame and is not touched.</li>
 * </ul>
 * What a skipped frame leaves to the next recording frame (at most one sample interval later):
 * stopping the trail because the elytra model or its emitters changed. Those checks need the query.
 *
 * <p>Read from the mod's renderer, not seen in game: the length of the trail no longer contains
 * the piece from the last recorded point to the wing tip, so the width ramp at the start of the
 * trail ("Start Ramp Distance") is measured from up to one sample interval further back. That
 * only reaches the drawn part of the trail at low speed, where the first drawn bit is still faded.
 *
 * <p>Switch for comparing, in config/vanilla-finest-fixes.properties (read again within a
 * second): {@value #KEY}=false queries on every frame, as the mod does on its own.
 */
public final class FirstPersonSnap {
    public static final String KEY = "elytratrails.first_person_snap_skip";

    /** How many recorded points back the moved trail end can change the trail (newest counted). */
    private static final int REACH = 3;
    /** Kept free below the fade time, in ms. The mod's clock is the same value all frame long. */
    private static final long MARGIN_MS = 10;
    private static final long SETTING_RECHECK_MS = 1000;

    private static int playerId = Integer.MIN_VALUE;
    /** Times of the newest recorded points of the player's own trail, newest first; 0 = none. */
    private static final long[] RECORDED = new long[REACH];
    private static int emitterCount;
    private static List<?> lastEmitters;

    private static long settingCheckedAt = -SETTING_RECHECK_MS;
    private static boolean enabled = true;

    private FirstPersonSnap() {}

    /**
     * True when the wing query for this player can be left out on this frame.
     *
     * @param recording the mod's own decision whether this frame records trail points
     * @param now       the mod's clock (the one trail points and the renderer use), in ms
     */
    public static boolean skip(Entity player, boolean recording, long now) {
        if (recording) return false;
        if (player.getId() != playerId) return false;
        long oldest = RECORDED[REACH - 1];
        if (oldest == 0 || now < oldest) return false;

        ModConfig config = ElytraTrailsClient.getConfig();
        if (config == null || !config.alwaysSnapTrail || !config.fadeFirstPersonTrail
                || !(config.firstPersonFadeTime > 0)) {
            return false;
        }
        // The renderer hides a part while its age in seconds is not above (float) firstPersonFadeTime.
        long hiddenMs = (long) ((float) config.firstPersonFadeTime * 1000f) - MARGIN_MS;
        if (now - oldest > hiddenMs) return false;

        return ownTrailInFirstPerson(player) && enabled();
    }

    /**
     * Called after the mod's own wing query ran for a player.
     *
     * @param emitters what it found, or null when the mod records nothing from this result
     * @param keep     true where a skipped frame needs these emitters again ({@link #lastEmitters()})
     */
    public static void queried(Entity player, boolean recording, long now, List<?> emitters, boolean keep) {
        if (!recording) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || player.getId() != minecraft.player.getId()) return;
        if (emitters == null || emitters.isEmpty()) {
            forget();
            return;
        }
        // Contrails can rebuild its group when changing between two and four tips.
        if (player.getId() != playerId || emitterCount != emitters.size()) {
            forget();
            playerId = player.getId();
            emitterCount = emitters.size();
        }
        if (RECORDED[0] != now) {
            System.arraycopy(RECORDED, 0, RECORDED, 1, REACH - 1);
            RECORDED[0] = now;
        }
        lastEmitters = keep ? List.copyOf(emitters) : null;
    }

    /**
     * The emitters of the last recording frame, for the versions where an empty answer would stop
     * the trail (1.4.9, 1.5.1). Null when there are none.
     */
    public static List<?> lastEmitters() {
        return lastEmitters;
    }

    private static void forget() {
        java.util.Arrays.fill(RECORDED, 0);
        emitterCount = 0;
        lastEmitters = null;
        playerId = Integer.MIN_VALUE;
    }

    /** The same test as TrailRenderer's isFirstPerson. */
    private static boolean ownTrailInFirstPerson(Entity player) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
                && player.getId() == minecraft.player.getId()
                && minecraft.options.getCameraType().isFirstPerson()
                && minecraft.getCameraEntity() == minecraft.player;
    }

    private static boolean enabled() {
        long now = TrailSkip.now();
        if (now - settingCheckedAt >= SETTING_RECHECK_MS) {
            settingCheckedAt = now;
            enabled = "true".equalsIgnoreCase(FixesSettings.get(KEY, "true").trim());
        }
        return enabled;
    }
}
