package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.rendering.TrailManager;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import dbrighthd.elytratrails.util.TimeUtil;
import io.github.hiveko.vanillafinest.fixes.elytratrails.FirstPersonSnap;
import io.github.hiveko.vanillafinest.fixes.elytratrails.WorldEntryWarmUp;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Elytra Contrails 1.4.9 (1.21.11): in first person, the wing query is left out on the frames that
 * record no trail point ({@link FirstPersonSnap}).
 *
 * <p>In this version the query answers with a plain list, and an empty list stops the trail. So a
 * skipped frame gets the list of the last recording frame: with it the mod stops nothing, records
 * nothing (it is not a recording frame) and goes on. Its player model search for EMF trail
 * spawners still runs as before on these frames. That search adds what it finds to the sampler's
 * list for the frame, behind the wing emitters, so the hook files the wing emitters there first,
 * as the query itself does. Without them the list would hold the model's emitters only, and the
 * renderer would read past its end.
 *
 * <p>The first hook also runs the first wing query of the session when a world is entered
 * ({@link WorldEntryWarmUp}).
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
            probe.getPlayerTrailEmitterPositions(minecraft.player,
                    minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), ElytraTrailsClient.getConfig());
            WorldEntryWarmUp.probeBody(minecraft, probe);
        } catch (RuntimeException | LinkageError e) {
            failure = e;
        }
        WorldEntryWarmUp.ran(start, failure);
    }

    @SuppressWarnings("unchecked")
    @WrapOperation(method = "gatherPlayerTrails",
            at = @At(value = "INVOKE", target = "Ldbrighthd/elytratrails/rendering/WingTipSampler;getPlayerTrailEmitterPositions(Lnet/minecraft/world/entity/Avatar;FLdbrighthd/elytratrails/config/ModConfig;)Ljava/util/List;"),
            require = 0)
    private List<Emitter> vanillaFinest$firstPersonSnap(WingTipSampler sampler, Avatar player, float partialTick, ModConfig config,
                                                      Operation<List<Emitter>> original) {
        boolean recording = vanillaFinest$recording;
        long now = TimeUtil.currentMillis();
        if (FirstPersonSnap.skip(player, recording, now)) {
            List<Emitter> last = (List<Emitter>) FirstPersonSnap.lastEmitters();
            if (last != null && !last.isEmpty()) {
                // The query also files its answer in the sampler's list for this frame, and the player
                // model search that follows adds the model's EMF emitters behind it. The renderer reads
                // that list by each trail's number, so the wing emitters must be in it, in front.
                sampler.gatheredTrailsThisFrame.put(player.getId(), last);
                return last;
            }
        }
        List<Emitter> result = original.call(sampler, player, partialTick, config);
        FirstPersonSnap.queried(player, recording, now, result, true);
        return result;
    }
}
