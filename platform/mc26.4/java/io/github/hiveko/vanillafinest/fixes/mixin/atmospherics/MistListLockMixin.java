package io.github.hiveko.vanillafinest.fixes.mixin.atmospherics;

import io.github.hiveko.vanillafinest.fixes.atmospherics.MistLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Atmospherics air haze crash with AsyncParticles (26.4, Atmospherics 2.6.9): every place that changes or walks the
 * list of live mist particles holds {@link MistLock}. The constructor takes it just before it looks up its profile's
 * list and lets it go right after adding itself; {@code extractAirHaze} and {@code hasNearbyActive} hold it for their
 * whole run. Read from the 2.6.9 jar: the list is only touched in these three places.
 */
@Pseudo
@Mixin(targets = "com.beash.atmospherics.particle.AmbientMistParticle", remap = false)
public abstract class MistListLockMixin {
    @Inject(method = "<init>", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private void vanillaFinestFixes$lockBeforeAdd(CallbackInfo ci) {
        MistLock.lock();
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
            shift = At.Shift.AFTER))
    private void vanillaFinestFixes$unlockAfterAdd(CallbackInfo ci) {
        MistLock.unlock();
    }

    @Inject(method = "extractAirHaze", at = @At("HEAD"))
    private static void vanillaFinestFixes$lockExtract(CallbackInfo ci) {
        MistLock.lock();
    }

    @Inject(method = "extractAirHaze", at = @At("RETURN"))
    private static void vanillaFinestFixes$unlockExtract(CallbackInfo ci) {
        MistLock.unlock();
    }

    @Inject(method = "hasNearbyActive", at = @At("HEAD"))
    private static void vanillaFinestFixes$lockNearby(CallbackInfoReturnable<Boolean> cir) {
        MistLock.lock();
    }

    @Inject(method = "hasNearbyActive", at = @At("RETURN"))
    private static void vanillaFinestFixes$unlockNearby(CallbackInfoReturnable<Boolean> cir) {
        MistLock.unlock();
    }
}
