package io.github.hiveko.vanillafinest.fixes.mixin.skinshuffle;

import io.github.hiveko.vanillafinest.fixes.skinshuffle.PresetKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skin Shuffle's first nine skins get the quick-change keys 1 to 9 by their place in the list
 * ({@link PresetKeys}): before every save, and after the list is loaded. Skin Shuffle is targeted by
 * name; if its code changes, nothing happens.
 */
@Pseudo
@Mixin(targets = "dev.imb11.skinshuffle.client.config.SkinPresetManager", remap = false)
public abstract class SkinPresetManagerMixin {
    @Inject(method = "savePresets", at = @At("HEAD"), require = 0, remap = false)
    private static void vanillaFinest$numberBeforeSave(CallbackInfo ci) {
        PresetKeys.number();
    }

    @Inject(method = "loadPresets", at = @At("RETURN"), require = 0, remap = false)
    private static void vanillaFinest$numberAfterLoad(CallbackInfo ci) {
        PresetKeys.numberAndSave();
    }
}
