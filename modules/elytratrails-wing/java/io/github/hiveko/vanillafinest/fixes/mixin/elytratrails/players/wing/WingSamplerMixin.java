package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.wing;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.WingReuse;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WingTipSampler.class)
public abstract class WingSamplerMixin {
    @WrapOperation(method = "extractElytraRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V"), allow = 1)
    private void vf$reuseWing(EntityRenderer<?, ?> renderer, Entity player, EntityRenderState blank, float partial,
                              Operation<Void> original, @Share("wing") LocalRef<EntityRenderState> selected) {
        selected.set(null);
        var copy = WingReuse.tryCopy(renderer, player, blank, partial);
        if (copy == null) {
            original.call(renderer, player, blank, partial);
        } else {
            ((ShadowList) copy).vf$privateShadows(blank.shadowPieces);
            copy.shadowRadius = blank.shadowRadius;
            selected.set(copy);
        }
    }

    @WrapOperation(method = "extractElytraRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"), allow = 1)
    private void vf$submitWing(EntityRenderDispatcher dispatcher, EntityRenderState state, CameraRenderState camera,
                               double x, double y, double z, PoseStack pose, SubmitNodeCollector output,
                               Operation<Void> original, @Share("wing") LocalRef<EntityRenderState> selected) {
        var copy = selected.get();
        original.call(dispatcher, copy == null ? state : copy, camera, x, y, z, pose, output);
        if (copy != null) WingReuse.submitted();
    }
}
