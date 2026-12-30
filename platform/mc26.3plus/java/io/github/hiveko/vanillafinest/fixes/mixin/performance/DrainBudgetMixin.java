package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import net.caffeinemc.mods.sodium.client.gpu.arena.ArenaAggregator.DefragBudget;
import net.caffeinemc.mods.sodium.client.gpu.arena.SharedBufferArena;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SharedBufferArena.class, remap = false)
abstract class DrainBudgetMixin {
    @Redirect(method = "continueEmptying(Lnet/caffeinemc/mods/sodium/client/gpu/arena/ArenaAggregator$DefragBudget;)Z",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gpu/arena/ArenaAggregator$DefragBudget;consumeElementCopy(JJ)V"),
            require = 1, allow = 1, remap = false)
    private void vfpPerf$chargeDrain(DefragBudget budget, long elements, long commands) {
        // Sodium passes a widened int command count as the byte argument here.
        // Aborted moves branch away before this site. Empty owners issue no copies.
        if (commands == 0) return;
        long bytes = elements * ((ArenaStrideAccessor) (Object) this).vfpPerf$stride();
        budget.consumeElementCopy(elements, bytes);
        // consumeElementCopy has already charged the first merged copy range.
        if (commands > 1) {
            var counter = (DrainCountAccessor) (Object) budget;
            counter.vfpPerf$setRemainingCopies(counter.vfpPerf$remainingCopies() - ((int) commands - 1));
        }
    }
}
