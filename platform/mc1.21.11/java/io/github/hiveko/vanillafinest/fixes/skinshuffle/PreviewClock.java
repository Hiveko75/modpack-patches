package io.github.hiveko.vanillafinest.fixes.skinshuffle;

import com.mojang.blaze3d.Blaze3D;

/**
 * A clock in game ticks that runs at 20 per second of real time, for Skin Shuffle's skin previews (Skin Shuffle
 * 2.10, 2.11, 2.15 and 2.16).
 * <p>
 * Skin Shuffle keeps a clock of its own, {@code SkinShuffleClient.TOTAL_TICK_DELTA}, and uses it as the preview
 * player's age: the idle arm sway, the small walk motion, the colour of the "Loading" text, and through Entity Model Features
 * every resource pack animation that reads {@code age} (Fresh Animations: Player Extension breathes with it; before 2.15
 * the module holds that age still, see {@link PreviewHead}). It
 * advances that clock once per frame by {@code DeltaTracker.getGameTimeDeltaPartialTick(true)}. That value is not
 * the time since the last frame: it is how far the current tick has got, between 0 and 1. Added up frame after
 * frame it comes to about half a tick per frame, so the clock runs at about (frames per second / 40) times real
 * speed: 1.5 times at 60 frames per second, 6 times at 240. The previews breathe and sway faster the higher the
 * frame rate.
 * <p>
 * The two places that read Skin Shuffle's clock get this one instead (see the two mixins in
 * {@code mixin.skinshuffle}). It comes from the game's own real-time clock, the one Skin Shuffle already uses
 * to turn the preview, so it needs no hook of its own and does not stop in the pause menu.
 */
public final class PreviewClock {
    /**
     * Skin Shuffle hands the age to Entity Model Features modulo this many ticks (23 minutes). The clock wraps at
     * the same point, in double precision, so the float it returns always resolves about 1/500 of a tick.
     */
    private static final double WRAP = 27720.0;

    private PreviewClock() {}

    /** Ticks of real time, 20 per second, from 0 to 27720. */
    public static float ticks() {
        return (float) ((Blaze3D.getTime() * 20.0) % WRAP);
    }
}
