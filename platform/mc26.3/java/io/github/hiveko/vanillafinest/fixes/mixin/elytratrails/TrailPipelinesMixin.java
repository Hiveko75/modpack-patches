package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import io.github.hiveko.vanillafinest.fixes.elytratrails.TrailWarmUp;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class TrailPipelinesMixin {
    // Successful initial load and successful reloads, after ShaderManager installs the new cache.
    // HEAD is before the one-time onGameLoadFinished call. No player or world is required.
    @Inject(method = "onResourceLoadFinished(Lnet/minecraft/client/GameLoadCookie;)V",
            at = @At("HEAD"), require = 0)
    private void vf$prepareTrailPipelines(CallbackInfo ci) {
        TrailWarmUp.prepare((Minecraft) (Object) this);
    }
}
