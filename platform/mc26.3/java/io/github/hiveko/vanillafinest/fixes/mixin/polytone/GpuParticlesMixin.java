package io.github.hiveko.vanillafinest.fixes.mixin.polytone;

import java.lang.reflect.Method;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import io.github.hiveko.vanillafinest.fixes.shaders.PolytoneGpuAfterShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While an Iris shader pack is in use, Polytone's GPU particle pass is not added to the frame graph; the same
 * drawing call is kept and run after Iris' final pass ({@link PolytoneGpuAfterShaders}). The cancel point is just
 * before the pass is added, so Polytone's clean-up of closed particle buffers above it still runs. Polytone module
 * (26.3, Polytone 26.3-6.9.x); targeted by name, require = 0, so another Polytone version only loses the fix.
 *
 * <p>The projection in use when Polytone would add its pass (the level's own) is kept with the call and set again
 * for the drawing: by the time Iris' final pass is done, the hand has been drawn with its own projection (another
 * field of view and depth range), and particles drawn with that one land in the wrong place and fail the depth
 * test far away. The fog and projection that were set before the drawing are put back afterwards.
 */
@Mixin(targets = "net.mehvahdjukaar.polytone.content.particle.gpu.GpuParticles", remap = false)
public abstract class GpuParticlesMixin {
    @Inject(
            method = "addRenderPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/renderer/LevelTargetBundle;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lnet/minecraft/world/phys/Vec3;JF)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;addPass(Ljava/lang/String;)Lcom/mojang/blaze3d/framegraph/FramePass;"),
            cancellable = true, require = 0, remap = false)
    private void vanillaFinest$drawAfterShaders(FrameGraphBuilder builder, LevelTargetBundle targets, GpuBufferSlice fog,
                                                Vec3 camera, long gameTime, float partialTick, CallbackInfo ci) {
        if (!PolytoneGpuAfterShaders.deferring()) return;
        Object self = this;
        Method render;
        try {
            render = PolytoneGpuAfterShaders.renderMethod(self.getClass());
        } catch (ReflectiveOperationException | RuntimeException e) {
            PolytoneGpuAfterShaders.turnOff(e);
            return; // Polytone adds its pass as before
        }
        GpuBufferSlice projection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType projectionType = RenderSystem.getProjectionType();
        PolytoneGpuAfterShaders.defer(() -> {
            GpuBufferSlice fogBefore = RenderSystem.getShaderFog();
            RenderSystem.backupProjectionMatrix();
            RenderSystem.setShaderFog(fog);
            if (projection != null && projectionType != null) RenderSystem.setProjectionMatrix(projection, projectionType);
            try {
                render.invoke(self, Minecraft.getInstance().gameRenderer.mainRenderTarget(), camera, gameTime, partialTick);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e.getCause() != null ? e.getCause() : e);
            } finally {
                RenderSystem.restoreProjectionMatrix();
                if (fogBefore != null) RenderSystem.setShaderFog(fogBefore);
            }
        });
        ci.cancel();
    }
}
