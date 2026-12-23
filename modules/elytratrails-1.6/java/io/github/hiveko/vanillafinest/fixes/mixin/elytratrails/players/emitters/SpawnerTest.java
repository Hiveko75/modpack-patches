package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters;

import dbrighthd.elytratrails.compat.emf.EmfWingTipHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EmfWingTipHooks.class)
public interface SpawnerTest {
    @Invoker("matchesKeyword")
    static boolean vf$isEmitter(String name) { throw new AssertionError(); }
}
