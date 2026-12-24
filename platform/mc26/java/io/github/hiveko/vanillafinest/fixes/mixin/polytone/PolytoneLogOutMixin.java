package io.github.hiveko.vanillafinest.fixes.mixin.polytone;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Polytone module (26.2, 26.1.2): Polytone frees the textures of its coloured light volume when you leave a
 * world, from Fabric's disconnect event. On leaving a single player world that event comes on the network
 * thread, so the first texture delete stopped with "Rendersystem called from wrong thread": the texture was
 * not freed, and the disconnect listeners after Polytone's were skipped. When the call comes from another
 * thread, it is handed to the game's main thread and runs there instead, the same work a moment later.
 * Polytone is targeted by name; without it nothing happens.
 */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.Polytone", remap = false)
public abstract class PolytoneLogOutMixin {
    @Inject(method = "onLogOut", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void vanillaFinest$onMainThread(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.isSameThread()) return;
        ci.cancel();
        minecraft.execute(() -> {
            try {
                Class.forName("net.mehvahdjukaar.polytone.Polytone").getMethod("onLogOut").invoke(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("Modpack Patches").warn("Polytone: could not run its log-out cleanup on the main thread", e);
            }
        });
    }
}
