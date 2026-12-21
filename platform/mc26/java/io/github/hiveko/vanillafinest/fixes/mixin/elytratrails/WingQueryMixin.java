package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.elytratrails.WingQuery;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Elytra Contrails (1.5.1 and 1.6.x: 26.1.2 to 26.4): marks the private draw of a flying player that the wing query makes, so the
 * player's layer loop can leave the armor layer out of it ({@link WingQuery}, {@link WingQueryLayersMixin}).
 * Only the wing query is marked; the mod's separate player model search for EMF trail emitters is another
 * method and keeps every layer.
 *
 * <p>require = 0: with another build of the mod only this saving is lost.
 */
@Mixin(WingTipSampler.class)
public abstract class WingQueryMixin {
    @WrapOperation(method = "extractElytraRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"),
            require = 0, allow = 1)
    private void vanillaFinest$markWingQuery(EntityRenderDispatcher dispatcher, EntityRenderState state, CameraRenderState camera,
                                             double x, double y, double z, PoseStack pose, SubmitNodeCollector submits,
                                             Operation<Void> original) {
        EntityRenderState before = WingQuery.enter(state);
        try {
            original.call(dispatcher, state, camera, x, y, z, pose, submits);
        } finally {
            WingQuery.leave(before);
        }
    }
}
