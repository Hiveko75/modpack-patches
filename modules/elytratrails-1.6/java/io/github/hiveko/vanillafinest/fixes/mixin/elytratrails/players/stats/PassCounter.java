package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.stats;

import dbrighthd.elytratrails.rendering.TrailManager;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TrailManager.class)
public abstract class PassCounter {
    @Inject(method = "gatherPlayerTrails", at = @At("HEAD"))
    private void vf$countPass(Minecraft mc, boolean recording, CallbackInfo ci) {
        Counts.pass(recording);
    }
}
