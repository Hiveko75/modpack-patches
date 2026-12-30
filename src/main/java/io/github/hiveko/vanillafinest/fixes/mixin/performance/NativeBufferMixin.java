package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import java.lang.ref.Reference;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.caffeinemc.mods.sodium.client.util.NativeBuffer", remap = false)
abstract class NativeBufferMixin {
    @Shadow @Final private static Reference2ReferenceMap<?, ?> ACTIVE_BUFFERS;
    @Unique private Reference<?> vfpPerf$key;

    // Save the exact phantom key Sodium creates. Never allocate a second reference.
    @ModifyArg(method = "<init>(I)V", index = 0, allow = 1, at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/Reference2ReferenceMap;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object vfpPerf$remember(Object key) {
        vfpPerf$key = (Reference<?>) key;
        return key;
    }

    // Only successful explicit frees retire their tracker. Leave failed frees,
    // leaked buffers, allocation retries and the original reclaim loop alone.
    @Inject(method = "free()V", at = @At("RETURN"), allow = 1)
    private void vfpPerf$retire(CallbackInfo ci) {
        try {
            Reference<?> key = vfpPerf$key;
            if (key != null) {
                key.clear();
                ACTIVE_BUFFERS.remove(key);
                vfpPerf$key = null;
            }
        } finally {
            // Keep the referent alive until clear() prevents queue delivery.
            Reference.reachabilityFence(this);
        }
    }
}
