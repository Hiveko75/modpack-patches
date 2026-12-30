package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.StateLink;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class LivingStateMixin implements StateLink {
    @Unique private transient Object vfpPerf$owner;
    @Unique private transient LivingEntity vfpPerf$entity;

    @Override public void vfpPerf$bind(LivingEntity entity) {
        vfpPerf$entity = entity;
        vfpPerf$owner = this;
    }

    @Override public LivingEntity vfpPerf$lookup() {
        // Fixes' WingReuse makes a shallow copy. It was never a key in BY_STATE.
        return vfpPerf$owner == this ? vfpPerf$entity : null;
    }
}
