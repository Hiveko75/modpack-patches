package io.github.hiveko.vanillafinest.fixes.mixin.iris;

import io.github.hiveko.vanillafinest.fixes.shaders.ShaderParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shader particles module (Minecraft 26.x, needs Iris): the particles listed in the settings (by default the air
 * haze of the Vanilla Finest Atmosphere pack) are not spawned while a shader pack is in use
 * ({@link ShaderParticles}). The hook is the game's own method that every particle spawned on the client goes
 * through, so it does not depend on how a mod or resource pack spawns the particle.
 */
@Mixin(ClientLevel.class)
public abstract class ShaderParticlesMixin {
    @Inject(method = "doAddParticle", at = @At("HEAD"), cancellable = true)
    private void vanillaFinest$hideWithShaders(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow,
                                               double x, double y, double z, double xd, double yd, double zd,
                                               CallbackInfo ci) {
        if (ShaderParticles.hidden(particle)) ci.cancel();
    }
}
