package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.rendering.TrailManager;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import dbrighthd.elytratrails.util.ElytraTimeUtil;
import io.github.hiveko.vanillafinest.fixes.elytratrails.FirstPersonSnap;
import io.github.hiveko.vanillafinest.fixes.elytratrails.NotThisFrame;
import io.github.hiveko.vanillafinest.fixes.elytratrails.UnfoldingWings;
import io.github.hiveko.vanillafinest.fixes.elytratrails.WorldEntryWarmUp;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Elytra Contrails 1.6.x (26.2, 26.3, 26.4): in first person, the wing query is left out on the
 * frames that record no trail point ({@link FirstPersonSnap}).
 *
 * <p>A skipped frame gets the answer the mod itself gives while the wings are still unfolding:
 * "not valid on this frame". The mod then goes on to the next player. It stops no trail, and it
 * does not reach the player model search for EMF trail spawners either; both run again on the
 * next recording frame.
 *
 * <p>The same hooks carry two more savings: while the local player's wings are still unfolding, the
 * mod's own "not valid" answer is given without the query ({@link UnfoldingWings}), and the first
 * wing query of the session is run when a world is entered ({@link WorldEntryWarmUp}).
 *
 * <p>require = 0 on both hooks: with another build of the mod only these savings are lost. Without
 * the first hook every frame counts as a recording frame, so nothing is skipped.
 */
@Mixin(TrailManager.class)
public abstract class FirstPersonSnapMixin {
    @Unique
    private boolean vanillaFinest$recording = true;

    @Inject(method = "gatherPlayerTrails", at = @At("HEAD"), require = 0)
    private void vanillaFinest$noteRecording(Minecraft minecraft, boolean recordEmitter, CallbackInfo ci) {
        vanillaFinest$recording = recordEmitter;
        if (WorldEntryWarmUp.due(minecraft)) vanillaFinest$firstWingQuery(minecraft);
    }

    /** One wing query on a sampler of its own, so none of the mod's state is touched. */
    @Unique
    private static void vanillaFinest$firstWingQuery(Minecraft minecraft) {
        long start = System.nanoTime();
        Throwable failure = null;
        try {
            WingTipSampler probe = new WingTipSampler();
            probe.frameSetup(minecraft, ElytraTrailsClient.getConfig());
            probe.getPlayerTrailEmitterPositions(minecraft.player,
                    minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            WorldEntryWarmUp.probeBody(minecraft, probe);
        } catch (RuntimeException | LinkageError e) {
            failure = e;
        }
        WorldEntryWarmUp.ran(start, failure);
    }

    @WrapOperation(method = "gatherPlayerTrails",
            at = @At(value = "INVOKE", target = "Ldbrighthd/elytratrails/rendering/WingTipSampler;getPlayerTrailEmitterPositions(Lnet/minecraft/world/entity/Avatar;F)Ldbrighthd/elytratrails/rendering/WingTipSampler$PlayerEmitters;"),
            require = 0)
    private WingTipSampler.PlayerEmitters vanillaFinest$firstPersonSnap(WingTipSampler sampler, Avatar player, float partialTick,
                                                                      Operation<WingTipSampler.PlayerEmitters> original) {
        boolean recording = vanillaFinest$recording;
        long now = ElytraTimeUtil.currentMillis();
        if (FirstPersonSnap.skip(player, recording, now)) {
            return NotThisFrame.ANSWER;
        }
        WingTipSampler.PlayerEmitters result;
        if (UnfoldingWings.answerKnown(player, partialTick)) {
            result = NotThisFrame.ANSWER;
        } else {
            result = original.call(sampler, player, partialTick);
            UnfoldingWings.queried(player, partialTick, result);
        }
        FirstPersonSnap.queried(player, recording, now, result != null && result.valid() ? result.emitters() : null, false);
        return result;
    }
}
