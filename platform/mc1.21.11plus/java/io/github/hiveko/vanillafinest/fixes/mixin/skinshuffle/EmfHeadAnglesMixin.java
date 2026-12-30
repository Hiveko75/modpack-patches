package io.github.hiveko.vanillafinest.fixes.mixin.skinshuffle;

import io.github.hiveko.vanillafinest.fixes.skinshuffle.PreviewHead;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Entity Model Features' "head_yaw" and "head_pitch" for a player preview that has no entity: answered
 * from the preview's own state instead of 0, so a player model animated by a resource pack turns its
 * head after the mouse in Skin Shuffle's preview. Its frame length and age are held still, so the model
 * does not shiver. Entity Model Features is targeted by name; without it
 * (or when these methods are gone) nothing happens.
 */
@Pseudo
@Mixin(targets = "traben.entity_model_features.models.animation.math.EMFMath", remap = false)
public abstract class EmfHeadAnglesMixin {
    @Inject(method = "getHeadYaw", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void vanillaFinest$previewYaw(CallbackInfoReturnable<Float> cir) {
        if (PreviewHead.active()) cir.setReturnValue(PreviewHead.yaw());
    }

    @Inject(method = "getHeadPitch", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void vanillaFinest$previewPitch(CallbackInfoReturnable<Float> cir) {
        if (PreviewHead.active()) cir.setReturnValue(PreviewHead.pitch());
    }

    /**
     * A preview without an entity also has nowhere to keep the animation's own variables between frames:
     * every frame they start again at 0. Animations that ease a value in ("a little further each frame,
     * by the frame's length") or that move with the entity's age then come out a little different in every
     * frame, because the frame length and the part-tick are, and the model shivers. For such a preview both
     * get a fixed value, so every frame works out the same pose. (An age below 9 also keeps Fresh
     * Animations' player from easing the head angles in, which needs the kept variables.)
     */
    @Inject(method = "getFrameTime", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void vanillaFinest$previewFrameTime(CallbackInfoReturnable<Float> cir) {
        if (PreviewHead.active()) cir.setReturnValue(PreviewHead.FRAME_TIME);
    }

    @Inject(method = "getAge", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void vanillaFinest$previewAge(CallbackInfoReturnable<Float> cir) {
        if (PreviewHead.active()) cir.setReturnValue(PreviewHead.AGE);
    }
}
