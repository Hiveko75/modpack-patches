package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import org.spongepowered.asm.mixin.Mixin;

// PerformancePlugin.postApply adds the guarded branch without replacing the target method.
@Mixin(targets = "me.cortex.voxy.common.world.service.VoxelIngestService", remap = false)
abstract class VoxelIngestMixin {}
