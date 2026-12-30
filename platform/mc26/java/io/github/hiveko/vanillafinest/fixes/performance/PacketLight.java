package io.github.hiveko.vanillafinest.fixes.performance;

import net.minecraft.world.level.chunk.LevelChunk;

public interface PacketLight {
    void vfpPerf$initialize(LevelChunk chunk);
}
