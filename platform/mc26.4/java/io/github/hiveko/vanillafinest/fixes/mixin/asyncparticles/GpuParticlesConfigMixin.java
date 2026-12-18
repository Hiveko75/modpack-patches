package io.github.hiveko.vanillafinest.fixes.mixin.asyncparticles;

import io.github.hiveko.vanillafinest.fixes.asyncparticles.GpuParticlesWithShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AsyncParticles' GPU acceleration is reported as off while an Iris shader pack is in use
 * ({@link GpuParticlesWithShaders}). {@code ConfigHelper.isGpuParticles()} is the one place AsyncParticles 26.4.2.0
 * reads the setting from (it only returns {@code AsyncParticlesConfig.rendering$gpuAcceleration}); its GPU tick,
 * grouping and drawing hooks all ask it.
 */
@Pseudo
@Mixin(targets = "fun.qu_an.minecraft.asyncparticles.client.config.ConfigHelper", remap = false)
public abstract class GpuParticlesConfigMixin {
    @Inject(method = "isGpuParticles", at = @At("HEAD"), cancellable = true)
    private static void vanillaFinestFixes$offWithShaders(CallbackInfoReturnable<Boolean> cir) {
        if (GpuParticlesWithShaders.forceOff()) cir.setReturnValue(false);
    }
}
