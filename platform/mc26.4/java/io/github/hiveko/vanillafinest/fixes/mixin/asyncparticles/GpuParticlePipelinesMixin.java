package io.github.hiveko.vanillafinest.fixes.mixin.asyncparticles;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import io.github.hiveko.vanillafinest.fixes.asyncparticles.IrisFormatExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * AsyncParticles' GPU drawing with Iris 1.12.5 shader packs (AsyncParticles 26.4.2.0).
 * <p>
 * {@code GpuParticlePipelines.of} takes the particle pipeline of a layer, checks that its vertex format is Minecraft's
 * particle format, and builds (once per pipeline) a copy that reads AsyncParticles' own GPU-written vertices
 * ({@code IDENTITY_PARTICLE}: Position, UV0, Color, UV2), which it assigns to Iris' particle programs. Iris 1.12.5
 * extends the particle format with {@code mc_Entity} while a shader pack draws the world, so the check failed
 * ("Invalid vertex format") and the copy would have been built from the extended formats.
 * <p>
 * The whole call runs with Iris' extension skipped, so it sees the pipeline's own formats, exactly as with Iris 1.12.4.
 * The copy's {@code IDENTITY_PARTICLE} format is not one Iris extends, and Iris' shader programs feed a shader input that
 * the vertex data lacks ({@code mc_Entity} here) with a fixed zero, the same value Iris writes for a particle without an
 * id. GPU-drawn particles therefore look as they did with Iris 1.12.4. The switch is set back to its earlier value
 * afterwards, also when the call throws.
 */
@Pseudo
@Mixin(targets = "fun.qu_an.minecraft.asyncparticles.client.core.particle.gpu_acceleration.GpuParticlePipelines", remap = false)
public abstract class GpuParticlePipelinesMixin {
    @WrapMethod(method = "of", remap = false)
    private static RenderPipeline vanillaFinestFixes$withoutIrisExtension(RenderPipeline original, boolean translucent,
                                                                         Operation<RenderPipeline> call) {
        ThreadLocal<Boolean> skip = IrisFormatExtension.flag();
        if (skip == null) return call.call(original, translucent);
        Boolean before = skip.get();
        skip.set(Boolean.TRUE);
        try {
            return call.call(original, translucent);
        } finally {
            skip.set(before);
        }
    }
}
