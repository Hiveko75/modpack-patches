package io.github.hiveko.vanillafinest.fixes.mixin.performance;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.spongepowered.asm.mixin.Mixin;

// PerformancePlugin.postApply verifies the Iris redirect before guarding that one call.
@Mixin(value=RenderRegion.class, priority=800, remap=false)
abstract class IrisGeometryMixin {}
