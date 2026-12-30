package io.github.hiveko.vanillafinest.fixes.mixin.voxy;

import io.github.hiveko.vanillafinest.fixes.voxy.ResizeRefresh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Tells the resize refresh ({@link ResizeRefresh}) when a new Voxy renderer has drawn its first frames. The hook
 * sits where the renderer hands the screen size to its viewport ({@code setupViewport}, once per frame for the
 * main view and once for Iris' shadow pass); the size itself is passed on unchanged. Each renderer asks once.
 * While a refresh is under way, every renderer also tells it the height of each main-view frame.
 * Voxy module (26.3, Voxy 0.2.20 only; see {@link io.github.hiveko.vanillafinest.fixes.MixinPlugin});
 * targeted by name.
 */
@Mixin(targets = "me.cortex.voxy.client.core.VoxyRenderSystem", remap = false)
public abstract class VoxyRenderSystemMixin {
    @Unique
    private int vanillaFinest$frames;      // main-view frames this renderer has set up, counted until it has asked
    @Unique
    private int vanillaFinest$delay;
    @Unique
    private boolean vanillaFinest$done;

    @ModifyArgs(method = "setupViewport",
            at = @At(value = "INVOKE",
                    target = "Lme/cortex/voxy/client/core/rendering/Viewport;setScreenSize(II)Lme/cortex/voxy/client/core/rendering/Viewport;"),
            remap = false)
    private void vanillaFinest$countFrames(Args args) {
        if (this.vanillaFinest$done && !ResizeRefresh.holding()) {
            return;
        }
        if (ResizeRefresh.shadowPass()) {
            return;
        }
        ResizeRefresh.voxyFrame(args.<Integer>get(1));     // the height: the refresh counts frames at the other size
        if (this.vanillaFinest$done) {
            return;
        }
        if (this.vanillaFinest$frames == 0) {
            this.vanillaFinest$delay = ResizeRefresh.delayFrames();
            if (this.vanillaFinest$delay < 0) {
                this.vanillaFinest$done = true;
                return;
            }
        }
        if (++this.vanillaFinest$frames > this.vanillaFinest$delay) {
            this.vanillaFinest$done = true;
            ResizeRefresh.request();
        }
    }
}
