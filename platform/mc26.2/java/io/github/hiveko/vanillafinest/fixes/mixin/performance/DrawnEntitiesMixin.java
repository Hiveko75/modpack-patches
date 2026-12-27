package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import java.util.Map;
import io.github.hiveko.vanillafinest.fixes.performance.StateLink;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "strm.touchnmotion.interaction.DrawnEntities", remap = false)
abstract class DrawnEntitiesMixin {
    // Replace only storage. The mod still decides who is tracked and whether
    // an entity was removed. Non-state callers keep the original map.
    @Redirect(method = "filled(Ljava/lang/Object;Lnet/minecraft/world/entity/LivingEntity;)V",
            allow = 1, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object vfpPerf$store(Map<Object, Object> map, Object state, Object value) {
        if (state instanceof StateLink link) {
            LivingEntity old = link.vfpPerf$lookup();
            link.vfpPerf$bind((LivingEntity) value);
            return old;
        }
        return map.put(state, value);
    }

    @Redirect(method = "of(Ljava/lang/Object;)Lnet/minecraft/world/entity/LivingEntity;",
            allow = 1, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object vfpPerf$read(Map<?, ?> map, Object state) {
        return state instanceof StateLink link ? link.vfpPerf$lookup() : map.get(state);
    }
}
