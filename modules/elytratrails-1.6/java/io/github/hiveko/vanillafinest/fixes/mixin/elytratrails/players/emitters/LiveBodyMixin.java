package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters;

import dbrighthd.elytratrails.api.ElytraTrailsAPI;
import dbrighthd.elytratrails.compat.ModStatuses;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.elytratrails.PlayerModelSkip;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerModelSkip.class, remap = false)
public abstract class LiveBodyMixin {
    @Shadow @Final private static WingTipSampler.EntityEmitters NO_EMITTERS;

    @Inject(method = "skip", at = @At("HEAD"), cancellable = true)
    private static void vf$live(Entity player, CallbackInfoReturnable<WingTipSampler.EntityEmitters> cir) {
        // The 1.6.11 generic EMF branch excludes API overrides, and vanilla fallback excludes avatars.
        // Every other player needs the actual current layers. A stale empty result can hide a new emitter.
        cir.setReturnValue(!ModStatuses.EMF_LOADED || ElytraTrailsAPI.entityHasAnyTrailOverrides(player)
                ? NO_EMITTERS : null);
    }

    @Inject(method = "observe", at = @At("HEAD"), cancellable = true)
    private static void vf$noTimer(Entity player, WingTipSampler.EntityEmitters result, CallbackInfo ci) {
        ci.cancel();
    }
}
