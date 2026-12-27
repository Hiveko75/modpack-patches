package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import net.caffeinemc.mods.sodium.client.gpu.arena.ArenaAggregator.DefragBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = DefragBudget.class, remap = false)
public interface DrainCountAccessor {
    @Accessor("copyCount") int vfpPerf$remainingCopies();
    @Accessor("copyCount") void vfpPerf$setRemainingCopies(int count);
}
