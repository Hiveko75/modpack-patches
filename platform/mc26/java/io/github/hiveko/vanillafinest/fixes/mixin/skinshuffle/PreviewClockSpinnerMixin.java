package io.github.hiveko.vanillafinest.fixes.mixin.skinshuffle;

import io.github.hiveko.vanillafinest.fixes.skinshuffle.PreviewClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Skin Shuffle (2.10, 2.11, 2.15 and 2.16): the "Loading" text of a skin preview changes colour by the same real-time clock
 * as the preview player (see {@link PreviewClock}); with Skin Shuffle's own clock it cycled faster the higher the
 * frame rate. Skin Shuffle is targeted by name; if its code changes, nothing happens.
 */
@Pseudo
@Mixin(targets = "dev.imb11.skinshuffle.client.gui.renderer.SkinPreviewRenderer", remap = false)
public abstract class PreviewClockSpinnerMixin {
    @Redirect(method = "renderLoadingIndicator", at = @At(value = "FIELD", opcode = 178 /* GETSTATIC */,
            target = "Ldev/imb11/skinshuffle/client/SkinShuffleClient;TOTAL_TICK_DELTA:F", remap = false),
            require = 0, remap = false)
    private float vanillaFinest$realTimeSpin() {
        return PreviewClock.ticks();
    }
}
