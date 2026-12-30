package io.github.hiveko.vanillafinest.fixes.mixin.voxy;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * For the resize refresh ({@link io.github.hiveko.vanillafinest.fixes.voxy.ResizeRefresh}) in its "window" mode:
 * what the fullscreen key does. Voxy module (26.3).
 */
@Mixin(Minecraft.class)
public interface MinecraftInvoker {
    @Invoker("toggleFullscreen")
    void vanillaFinest$toggleFullscreen();
}
