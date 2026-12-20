package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.rendering.TrailManager;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import dbrighthd.elytratrails.util.TimeUtil;
import io.github.hiveko.vanillafinest.fixes.elytratrails.FirstPersonSnap;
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
 * spawners still runs as before on these frames.
 *
 * <p>require = 0 on both hooks: with another build of the mod only this saving is lost. Without
 * the first hook every frame counts as a recording frame, so nothing is skipped.
 */
@Mixin(TrailManager.class)
public abstract class FirstPersonSnapMixin {
    @Unique
    private boolean vanillaFinest$recording = true;

    @Inject(method = "gatherPlayerTrails", at = @At("HEAD"), require = 0)
    private void vanillaFinest$noteRecording(Minecraft minecraft, boolean recordEmitter, CallbackInfo ci) {
        vanillaFinest$recording = recordEmitter;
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
            if (last != null && !last.isEmpty()) return last;
        }
        List<Emitter> result = original.call(sampler, player, partialTick, config);
        FirstPersonSnap.queried(player, recording, now, result);
        return result;
    }
}
