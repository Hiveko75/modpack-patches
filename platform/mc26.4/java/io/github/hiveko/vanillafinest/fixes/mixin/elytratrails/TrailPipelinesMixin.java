package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.hiveko.vanillafinest.fixes.elytratrails.TrailWarmUp;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extend only the reload's local entity list. Vanilla chooses the subpasses and maintains the cache. */
@Mixin(RenderPipelines.class)
public abstract class TrailPipelinesMixin {
    @ModifyExpressionValue(method = "dynamicPipelinesToPrecompile", require = 0, allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/pipeline/variant/EntityRenderPipelineVariant;values()Ljava/util/List;"))
    private static List<EntityRenderPipelineVariant> vanillaFinestFixes$trailPipelines(
            List<EntityRenderPipelineVariant> original) {
        return TrailWarmUp.include(original);
    }
}
