package io.github.hiveko.vanillafinest.fixes.mixin.iris;

import io.github.hiveko.vanillafinest.fixes.iris.WaterSky;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears the sky picture under water before Iris 1.12.5 leaves the sky step ({@link WaterSky}). The hook sits after the
 * game's own "no sky" branch and before SkyRenderer.prepare, where Iris returns. If Iris does not return, the
 * game clears the picture to the same colour once more when it draws the sky, so nothing changes.
 */
@Mixin(LevelRenderer.class)
public abstract class WaterSkyMixin {
    @Shadow @Final private LevelRenderState levelRenderState;
    @Shadow @Final private LevelTargetBundle targets;

    @Inject(method = "lambda$addSkyPass$0", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFog(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V"))
    private void vanillaFinest$clearOldSky(CallbackInfo ci) {
        WaterSky.clear(levelRenderState.cameraRenderState, targets);
    }
}
