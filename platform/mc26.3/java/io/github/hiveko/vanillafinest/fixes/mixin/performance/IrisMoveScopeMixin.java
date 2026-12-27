package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.IrisBatchGuard;
import net.caffeinemc.mods.sodium.client.gpu.arena.*;
import net.caffeinemc.mods.sodium.client.gpu.arena.ArenaAggregator.DefragBudget;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=DefragmentingBufferArena.class, remap=false)
abstract class IrisMoveScopeMixin {
    @Shadow private boolean defragmentRightwards(BufferSegment hole, DefragBudget budget) { throw new AssertionError(); }
    @Shadow private boolean defragmentLeftwards(BufferSegment hole, DefragBudget budget) { throw new AssertionError(); }

    @Redirect(method="defragmentDirectional",at=@At(value="INVOKE",
        target="Lnet/caffeinemc/mods/sodium/client/gpu/arena/DefragmentingBufferArena;defragmentRightwards(Lnet/caffeinemc/mods/sodium/client/gpu/arena/BufferSegment;Lnet/caffeinemc/mods/sodium/client/gpu/arena/ArenaAggregator$DefragBudget;)Z"),
        require=1,allow=1)
    private boolean vfpPerf$right(DefragmentingBufferArena arena, BufferSegment hole, DefragBudget budget) {
        var scope = IrisBatchGuard.enter();
        try { return defragmentRightwards(hole,budget); }
        finally { if (scope != null) scope.leave(); }
    }

    @Redirect(method="defragmentDirectional",at=@At(value="INVOKE",
        target="Lnet/caffeinemc/mods/sodium/client/gpu/arena/DefragmentingBufferArena;defragmentLeftwards(Lnet/caffeinemc/mods/sodium/client/gpu/arena/BufferSegment;Lnet/caffeinemc/mods/sodium/client/gpu/arena/ArenaAggregator$DefragBudget;)Z"),
        require=1,allow=1)
    private boolean vfpPerf$left(DefragmentingBufferArena arena, BufferSegment hole, DefragBudget budget) {
        var scope = IrisBatchGuard.enter();
        try { return defragmentLeftwards(hole,budget); }
        finally { if (scope != null) scope.leave(); }
    }
}
