package io.github.hiveko.vanillafinest.fixes.performance;

import net.minecraft.world.entity.LivingEntity;

public interface StateLink {
    void vfpPerf$bind(LivingEntity entity);
    LivingEntity vfpPerf$lookup();
}
