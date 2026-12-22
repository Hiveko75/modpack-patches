package io.github.hiveko.vanillafinest.fixes.mixin.skinshuffle;

import io.github.hiveko.vanillafinest.fixes.skinshuffle.PreviewClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Skin Shuffle (2.10, 2.11, 2.15 and 2.16): the preview player's age and walk motion take a clock that runs in real time, not
 * Skin Shuffle's own, which runs faster the higher the frame rate (see {@link PreviewClock}). Skin Shuffle is
 * targeted by name; if its code changes, nothing happens.
 */
@Pseudo
@Mixin(targets = "dev.imb11.skinshuffle.client.gui.renderer.GuiEntityRenderer", remap = false)
public abstract class PreviewClockEntityMixin {
    @Redirect(method = "createPlayerRenderState", at = @At(value = "FIELD", opcode = 178 /* GETSTATIC */,
            target = "Ldev/imb11/skinshuffle/client/SkinShuffleClient;TOTAL_TICK_DELTA:F", remap = false),
            require = 0, remap = false)
    private static float vanillaFinest$realTimeAge() {
        return PreviewClock.ticks();
    }
}
