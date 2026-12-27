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
    // By name only: this version of the mod names the game's classes by their run-time names. It has one filled and one of.
    @Redirect(method = "filled",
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

    @Redirect(method = "of",
            allow = 1, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object vfpPerf$read(Map<?, ?> map, Object state) {
        return state instanceof StateLink link ? link.vfpPerf$lookup() : map.get(state);
    }
}
