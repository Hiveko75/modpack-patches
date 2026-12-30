package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.settings;

import dbrighthd.elytratrails.config.pack.TrailPackConfigManager;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.TrailSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Invalidate after a completed pack reload, independently of the optional EMF trial. */
@Mixin(value = TrailPackConfigManager.class, remap = false)
public abstract class SettingsReloadMixin {
    @Inject(method = "reload", at = @At("RETURN"), require = 0)
    private static void vf$afterPackReload(CallbackInfo ci) {
        TrailSettings.reload();
    }
}
