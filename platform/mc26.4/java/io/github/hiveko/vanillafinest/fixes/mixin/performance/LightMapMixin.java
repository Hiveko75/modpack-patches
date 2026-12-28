package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.LightPages;
import io.github.hiveko.vanillafinest.fixes.performance.LightPageSource;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DataLayerStorageMap.class, remap = false)
abstract class LightMapMixin implements LightPageSource {
    // Only the client updating map receives a journal, never a published copy or a server map.
    @Unique private LightPages<DataLayer> vfpPerf$journal;

    @Override public LightPages<DataLayer> vfpPerf$writer() { return vfpPerf$journal; }

    @Override public void vfpPerf$preparePages(String layer, boolean verify) {
        if (vfpPerf$journal == null) vfpPerf$journal = new LightPages<>(layer, verify);
        vfpPerf$journal.prepare();
    }

    // Record actual key mutations independently of vanilla's section notification sets.
    @Inject(method = "setLayer(JLnet/minecraft/world/level/chunk/DataLayer;)V", at = @At("HEAD"), allow = 1)
    private void vfpPerf$markSet(long key, DataLayer layer, CallbackInfo ci) {
        if (vfpPerf$journal != null) vfpPerf$journal.changed(key);
    }

    @Inject(method = "copyDataLayer(J)Lnet/minecraft/world/level/chunk/DataLayer;", at = @At("HEAD"), allow = 1)
    private void vfpPerf$markCopy(long key, CallbackInfoReturnable<DataLayer> cir) {
        if (vfpPerf$journal != null) vfpPerf$journal.changed(key);
    }

    @Inject(method = "removeLayer(J)Lnet/minecraft/world/level/chunk/DataLayer;", at = @At("HEAD"), allow = 1)
    private void vfpPerf$markRemove(long key, CallbackInfoReturnable<DataLayer> cir) {
        if (vfpPerf$journal != null) vfpPerf$journal.changed(key);
    }
}
