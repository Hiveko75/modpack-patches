package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import java.util.function.Consumer;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The verified lighting predicate admits only fireflies and sonic booms. */
@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdynlights.engine.source.ParticleLightSourceBehavior", remap = false)
abstract class CampfireSmokeLightMixin {
    @Redirect(method = "tickParticle(Lnet/minecraft/client/particle/Particle;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"),
            require = 1, allow = 1, remap = false)
    private static void vfpPerf$dispatchParticleLight(Consumer<Object> dispatch, Object value) {
        // Avoid creating a client task for live vanilla smoke. Preserve death cleanup
        // and every other emitter. Never inspect the light-source set on a worker.
        if (value.getClass() == CampfireSmokeParticle.class && ((Particle) value).isAlive()) return;
        dispatch.accept(value);
    }
}
