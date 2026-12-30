package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import net.caffeinemc.mods.sodium.client.gpu.arena.BufferArena;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = BufferArena.class, remap = false)
public interface ArenaStrideAccessor {
    @Accessor("stride") int vfpPerf$stride();
}
