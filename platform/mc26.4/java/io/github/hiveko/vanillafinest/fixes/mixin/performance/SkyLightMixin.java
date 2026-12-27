package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.PacketLight;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ChunkSkyLightSources.class, remap = false)
abstract class SkyLightMixin implements PacketLight {
    @Shadow private static boolean isEdgeOccluded(BlockState above, BlockState below) {
        throw new AssertionError();
    }

    // Only on this chunk's own scanner, for the duration of packet initialization.
    @Unique private BlockState vfpPerf$clearAir;

    @Override public void vfpPerf$initialize(LevelChunk chunk) {
        var air = Blocks.AIR.defaultBlockState();
        var previous = vfpPerf$clearAir;
        vfpPerf$clearAir = isEdgeOccluded(air, air) ? null : air;
        try {
            chunk.initializeLightSources();
        } finally {
            vfpPerf$clearAir = previous;
        }
    }

    // Preserve the game's scan, including partial faces, coordinates, section
    // transitions and the sentinel. Other methods also call the predicate.
    @Redirect(method = "findLowestSourceY(Lnet/minecraft/world/level/chunk/ChunkAccess;III)I", allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/lighting/ChunkSkyLightSources;"
                    + "isEdgeOccluded(Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean vfpPerf$edge(BlockState above, BlockState below) {
        if (above == below && above == vfpPerf$clearAir && above != null) return false;
        return isEdgeOccluded(above, below);
    }
}
