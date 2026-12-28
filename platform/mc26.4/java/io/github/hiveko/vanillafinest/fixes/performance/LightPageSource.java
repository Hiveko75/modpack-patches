package io.github.hiveko.vanillafinest.fixes.performance;

import net.minecraft.world.level.chunk.DataLayer;

public interface LightPageSource {
    LightPages<DataLayer> vfpPerf$writer();
    void vfpPerf$preparePages(String layer, boolean verify);
}
