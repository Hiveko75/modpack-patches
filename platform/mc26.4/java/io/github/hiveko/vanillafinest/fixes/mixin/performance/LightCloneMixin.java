package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.LightCopyInvoke;
import io.github.hiveko.vanillafinest.fixes.performance.LightPageSource;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.chunk.DataLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = {
        "net.minecraft.world.level.lighting.BlockLightSectionStorage$BlockDataLayerStorageMap",
        "net.minecraft.world.level.lighting.SkyLightSectionStorage$SkyDataLayerStorageMap"
}, remap = false)
abstract class LightCloneMixin {
    // The bridge copy() simply calls the typed copy(). Only the latter invokes this clone.
    @Redirect(method = "copy", require = 0, at = @At(value = LightCopyInvoke.ID, args = "typedCopy=true",
            target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap;clone()Lit/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap;"))
    private Long2ObjectOpenHashMap<DataLayer> vfpPerf$cloneSections(Long2ObjectOpenHashMap<DataLayer> map) {
        var writer = ((LightPageSource) (Object) this).vfpPerf$writer();
        return writer == null ? map.clone() : writer.snapshot(map);
    }
}
