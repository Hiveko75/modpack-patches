package io.github.hiveko.vanillafinest.fixes.mixin.esm;

import io.github.hiveko.vanillafinest.fixes.esm.PackSounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Before Extreme Sound Muffler builds its sound list, the sounds that only resource packs define are added to its
 * "All" list ({@link PackSounds}). Extreme Sound Muffler module (26.x, the ESM version each jar lists; see
 * {@link io.github.hiveko.vanillafinest.fixes.MixinPlugin}); targeted by name, in the non-required configuration.
 */
@Mixin(targets = "com.leobeliik.extremesoundmuffler.gui.MufflerScreen", remap = false)
public abstract class MufflerScreenMixin {
    @Inject(method = "addSoundListButtons", at = @At("HEAD"), remap = false)
    private void vanillaFinest$packSounds(CallbackInfo ci) {
        PackSounds.addToList();
    }
}
