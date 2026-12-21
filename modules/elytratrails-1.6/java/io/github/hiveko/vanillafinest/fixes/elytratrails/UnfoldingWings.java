package io.github.hiveko.vanillafinest.fixes.elytratrails;

import dbrighthd.elytratrails.rendering.WingTipSampler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;

/**
 * Elytra Contrails 1.6.x: no wing query while your own wings are still unfolding.
 *
 * <p>For the first ten ticks of a glide the game draws the wings smaller than full size. The mod starts no trail
 * in that time: its wing query draws the player into its private list, finds the wings, sees that their scale is
 * below 1 and answers "not valid on this frame, no emitters". It does that on every sampled frame until the
 * wings are open.
 *
 * <p>After the mod itself gave that answer once in a glide of the local player, the same answer is given for
 * the rest of the unfolding without the draw. The first query that is due once the wings are open runs as
 * always, so the trail starts on the same frame as before.
 *
 * <p>"Still unfolding" is worked out the way the game does it for the wing scale: ticks of gliding plus the part
 * of the tick, squared, divided by 100, below 1. If another mod opens the wings faster than the game, the trail
 * would start up to that much later; the mod's own first answer is waited for so that a glide in which the mod
 * answers anything else is never touched. Not with Customizable Player Models, whose model store the query
 * resets.
 *
 * <p>Read from the mod's code (1.6.9 and 1.6.11), not measured here. Switch for comparing, in
 * config/vanilla-finest-fixes.properties: {@value #KEY}=false.
 */
public final class UnfoldingWings {
    public static final String KEY = "elytratrails.unfolding_reuse";

    private static final boolean CPM = FabricLoader.getInstance().isModLoaded("cpm");
    private static final SettingSwitch ENABLED = new SettingSwitch(KEY);

    private static int playerId = Integer.MIN_VALUE;
    /** The player's age in ticks when this glide began: the same number for every frame of one glide. */
    private static int glideStart;
    private static float lastAge;

    private UnfoldingWings() {}

    /** The game's own test for a wing scale below 1 (AvatarRenderState.fallFlyingScale). */
    static boolean unfolding(int glideTicks, float partialTick) {
        if (glideTicks < 0 || !(partialTick >= 0f && partialTick <= 1f)) return false;
        float age = glideTicks + partialTick;
        return age * age / 100f < 1f;
    }

    /** True when the mod's answer for this frame is known to be "not valid, no emitters" without asking. */
    public static boolean answerKnown(Avatar player, float partialTick) {
        if (player.getId() != playerId) return false;
        int ticks = player.getFallFlyingTicks();
        float age = ticks + partialTick;
        if (!player.isFallFlying() || player.tickCount - ticks != glideStart || age < lastAge
                || !unfolding(ticks, partialTick) || player != Minecraft.getInstance().player || !ENABLED.on()) {
            forget();
            return false;
        }
        lastAge = age;
        return true;
    }

    /** Called with the answer of every wing query the mod really ran. */
    public static void queried(Avatar player, float partialTick, WingTipSampler.PlayerEmitters answer) {
        if (answer == null || answer.valid() || !answer.emitters().isEmpty()) {
            if (player.getId() == playerId) forget();
            return;
        }
        if (CPM || player != Minecraft.getInstance().player || !player.isFallFlying()) return;
        int ticks = player.getFallFlyingTicks();
        if (!unfolding(ticks, partialTick) || !ENABLED.on()) return;
        playerId = player.getId();
        glideStart = player.tickCount - ticks;
        lastAge = ticks + partialTick;
    }

    private static void forget() {
        playerId = Integer.MIN_VALUE;
    }
}
