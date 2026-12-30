package io.github.hiveko.vanillafinest.fixes.mixin.voxy;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * For the resize refresh ({@link io.github.hiveko.vanillafinest.fixes.voxy.ResizeRefresh}): the method the window
 * calls when its framebuffer size changes. Voxy module (26.3).
 */
@Mixin(Window.class)
public interface WindowInvoker {
    @Invoker("onFramebufferResize")
    void vanillaFinest$onFramebufferResize(int width, int height);
}
