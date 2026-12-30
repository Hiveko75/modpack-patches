package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import org.spongepowered.asm.mixin.Mixin;

// PerformancePlugin.postApply adds the guarded branch without replacing the target method.
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTracker", remap = false)
abstract class ChunkTrackerMixin {}
