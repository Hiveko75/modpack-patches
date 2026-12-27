package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import net.caffeinemc.mods.sodium.client.gpu.arena.RegionAllocatorHandle;
import net.caffeinemc.mods.sodium.client.gpu.arena.SharedBufferArena;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SharedBufferArena.class, remap = false)
abstract class DrainNotifyMixin {
    @Redirect(method = "continueEmptying(Lnet/caffeinemc/mods/sodium/client/gpu/arena/ArenaAggregator$DefragBudget;)Z",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gpu/arena/RegionAllocatorHandle;notifyBufferChanged()V"),
            require = 1, allow = 1, remap = false)
    private void vfpPerf$skipDuplicateDrainNotification(RegionAllocatorHandle owner) {
        // transferOwnerTo already notified this owner. Only suppress the outer call.
    }
}
