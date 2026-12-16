package io.github.hiveko.vanillafinest.fixes.mixin.polytone;

import io.github.hiveko.vanillafinest.fixes.shaders.PolytoneGpuAfterShaders;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the Polytone GPU particle drawing kept by {@link GpuParticlesMixin} after Iris' final pass. Iris finishes
 * the level (composite and final passes) in its own callback just before {@code render} pops its matrix; with a
 * higher priority this callback is placed after Iris' one at the same spot, while the level's model-view matrix is
 * still on the stack. Polytone module (26.3).
 */
@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class LevelRendererGpuParticlesMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void vanillaFinest$frameStart(CallbackInfo ci) {
        PolytoneGpuAfterShaders.frameStart();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;popMatrix()Lorg/joml/Matrix4fStack;"))
    private void vanillaFinest$drawAfterShaders(CallbackInfo ci) {
        PolytoneGpuAfterShaders.drawPending();
    }
}
