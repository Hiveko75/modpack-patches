package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.hiveko.vanillafinest.fixes.performance.LightCopyInvoke;
import io.github.hiveko.vanillafinest.fixes.performance.LightPageSource;
import io.github.hiveko.vanillafinest.fixes.performance.PerformanceOptions;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LayerLightSectionStorage.class, remap = false)
abstract class LightCopyMixin {
    @Shadow @Final private LightLayer layer;
    @Shadow @Final protected LightChunkGetter chunkSource;
    @Shadow @Final protected DataLayerStorageMap<?> updatingSectionData;

    // One virtual invocation per copy, regardless of the concrete map's bridge method.
    @Inject(method = "swapSectionMap()V", require = 0, at = @At(value = LightCopyInvoke.ID,
            target = "Lnet/minecraft/world/level/lighting/DataLayerStorageMap;copy()Lnet/minecraft/world/level/lighting/DataLayerStorageMap;"))
    private void vfpPerf$copyStart(CallbackInfo ci) {
        if (chunkSource instanceof ClientChunkCache
                && RenderSystem.isOnRenderThread() && updatingSectionData instanceof LightPageSource source) {
            source.vfpPerf$preparePages(layer.name(), PerformanceOptions.VERIFY_LIGHT_PAGES);
        }
    }

    @Inject(method = "swapSectionMap()V", require = 0, at = @At(value = LightCopyInvoke.ID, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/level/lighting/DataLayerStorageMap;copy()Lnet/minecraft/world/level/lighting/DataLayerStorageMap;"))
    private void vfpPerf$copyEnd(CallbackInfo ci) {
        if (updatingSectionData instanceof LightPageSource source) {
            var writer = source.vfpPerf$writer();
            if (writer != null) writer.finish();
        }
    }
}
