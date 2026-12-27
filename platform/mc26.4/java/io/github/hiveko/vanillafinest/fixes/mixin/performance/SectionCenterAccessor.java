package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import net.minecraft.client.RotatingSectionStorage;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = RotatingSectionStorage.class, remap = false)
public interface SectionCenterAccessor {
    @Accessor("centerSectionPos")
    void vfpPerf$setCameraCenter(SectionPos center);
}
