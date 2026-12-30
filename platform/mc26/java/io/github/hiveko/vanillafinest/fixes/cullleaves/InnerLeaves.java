package io.github.hiveko.vanillafinest.fixes.cullleaves;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cull Leaves' inner-leaf check without temporary objects. Cull Leaves 4.1.2 asks, for every leaf block a
 * chunk rebuild draws while a resource pack sets {@code forceHideInnerLeaves}, whether all six neighbours are
 * leaves or have a full face towards it; such a block is not drawn at all. Its own code copies the list of
 * directions and creates a new position for every neighbour (7 objects per leaf block). This does the same
 * check with one direction list and one reusable position per thread (Sodium rebuilds chunks on several
 * threads at once).
 *
 * <p>The face test gets the neighbour's position; Cull Leaves passed the leaf's own. That only matters for
 * blocks whose shape depends on where they stand.
 */
public final class InnerLeaves {
    private static final Direction[] DIRECTIONS = Direction.values();
    // Three coordinates only. No level, block state or pack survives a call.
    private static final ThreadLocal<BlockPos.MutableBlockPos> NEIGHBOUR =
            ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    private InnerLeaves() {}

    /** True when every neighbour of {@code pos} is a leaf block or covers it with a full face. */
    public static boolean enclosed(BlockAndTintGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos neighbour = NEIGHBOUR.get();
        for (Direction direction : DIRECTIONS) {
            neighbour.setWithOffset(pos, direction);
            BlockState state = level.getBlockState(neighbour);
            if (!(state.getBlock() instanceof LeavesBlock)
                    && !state.isFaceSturdy(level, neighbour, direction.getOpposite())) {
                return false;
            }
        }
        return true;
    }
}
