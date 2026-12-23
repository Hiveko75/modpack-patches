package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.stats;

import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WingTipSampler.class)
public abstract class DrawCounter {
    @Inject(method = "extractElytraRenderState", at = @At("HEAD"))
    private void vf$countWing(Avatar player, float partial, CallbackInfoReturnable<?> cir) {
        Counts.wingDraws++;
    }

    @Inject(method = "extractEntityRenderState", at = @At("HEAD"))
    private void vf$countBody(Entity entity, float partial, CallbackInfoReturnable<?> cir) {
        if (entity instanceof Avatar) Counts.bodyDraws++;
    }
}
