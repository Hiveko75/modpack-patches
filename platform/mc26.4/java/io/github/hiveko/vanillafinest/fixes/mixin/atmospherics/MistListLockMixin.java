package io.github.hiveko.vanillafinest.fixes.mixin.atmospherics;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.hiveko.vanillafinest.fixes.atmospherics.MistLock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * Atmospherics 2.6.9 never removes a profile list from ACTIVE. A walk between lookup and
 * insertion sees the state before the add. Neither operation holds the lock across a hook.
 */
@Pseudo
@Mixin(targets = "com.beash.atmospherics.particle.AmbientMistParticle", remap = false)
public abstract class MistListLockMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Object vanillaFinestFixes$list(Map<?, ?> map, Object key, Function<?, ?> factory, Operation<Object> original) {
        return MistLock.call(original, map, key, factory);
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean vanillaFinestFixes$add(List<?> list, Object particle, Operation<Boolean> original) {
        return MistLock.call(original, list, particle);
    }

    @WrapMethod(method = "extractAirHaze")
    private static void vanillaFinestFixes$extract(QuadParticleRenderState state, ClientLevel level, Camera camera,
                                                  float tick, Operation<Void> original) {
        MistLock.call(original, state, level, camera, tick);
    }

    @WrapMethod(method = "hasNearbyActive")
    private static boolean vanillaFinestFixes$nearby(@Coerce Object profile, double x, double y, double z,
                                                    Operation<Boolean> original) {
        return MistLock.call(original, profile, x, y, z);
    }
}
