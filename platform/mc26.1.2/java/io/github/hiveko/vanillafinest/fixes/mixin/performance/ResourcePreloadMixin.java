package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.ResourcePreload;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
abstract class ResourcePreloadMixin {
    @Inject(method = "onResourceLoadFinished(Lnet/minecraft/client/Minecraft$GameLoadCookie;)V",
            at = @At("RETURN"))
    private void vfpPerf$afterLoad(CallbackInfo ci) {
        ResourcePreload.afterLoad((Minecraft) (Object) this);
    }
}
