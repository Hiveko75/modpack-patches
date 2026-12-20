package io.github.hiveko.vanillafinest.fixes.mixin.notenoughanimations;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Not Enough Animations 1.12.8: no search for powder snow while the player is gliding.
 *
 * <p>For every player model it draws, the mod asks each of its animations whether it applies
 * ({@code isValid}) and only then compares their priorities, body part by body part. The freezing
 * animation's answer is a walk over every block inside the player's box, looking for powder snow.
 *
 * <p>While the player's pose is FALL_FLYING that answer cannot matter. The mod's elytra animation is
 * always enabled, applies in exactly that pose, has priority 3000 and takes every body part; the
 * freezing animation has priority 400, and a part only goes to the higher priority. So in that pose
 * the freezing animation is told "no" before it looks at the blocks, and what is drawn is the same.
 * Elytra Contrails draws the gliding player's model once more on its own, so this ran twice a frame
 * in third person.
 *
 * <p>The mod is targeted by name and only its 1.12.8 (the module list); without it, or with another
 * build of the method, nothing happens.
 */
@Pseudo
@Mixin(targets = "dev.tr7zw.notenoughanimations.animations.fullbody.FreezingAnimation", remap = false)
public abstract class FreezingInFlightMixin {
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void vanillaFinest$notWhileGliding(CallbackInfoReturnable<Boolean> cir,
                                              @Local(argsOnly = true) AbstractClientPlayer player) {
        // The same test as the mod's ElytraAnimation.isValid.
        if (player.getPose() == Pose.FALL_FLYING) cir.setReturnValue(false);
    }
}
