package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.extract;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.compat.ModStatuses;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import dbrighthd.elytratrails.util.FlashBackUtil;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.SharedState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WingTipSampler.class)
public abstract class ExtractionMixin {
    @WrapOperation(method = "extractElytraRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V"), allow = 1)
    private void vf$wingState(EntityRenderer<?, ?> renderer, Entity player, EntityRenderState state, float partial,
                              Operation<Void> original) {
        var scope = SharedState.LOCAL.get();
        scope.extraction.clear();
        original.call(renderer, player, state, partial);
        if (scope.depth == 1 && !ModStatuses.CPM_LOADED && !FlashBackUtil.isInReplay()
                && (player.getClass() == LocalPlayer.class || player.getClass() == RemotePlayer.class)
                && renderer.getClass() == AvatarRenderer.class && state.getClass() == AvatarRenderState.class) {
            scope.extraction.remember(this, player, renderer, partial, state);
        }
    }

    @WrapOperation(method = "extractEntityRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"), allow = 1)
    private EntityRenderState vf$bodyState(EntityRenderDispatcher dispatcher, Entity entity, float partial,
                                            Operation<EntityRenderState> original) {
        if (entity instanceof LocalPlayer || entity instanceof RemotePlayer) {
            var scope = SharedState.LOCAL.get();
            if (scope.depth == 1) {
                // Wing lookup chooses a renderer using a blank AvatarRenderState. Body lookup uses the
                // actual entity. They can differ, e.g. for slim skins. Never reuse across renderers.
                var renderer = dispatcher.getRenderer(entity);
                EntityRenderState state = scope.extraction.take(this, entity, renderer, partial);
                if (state != null && renderer instanceof FinalizeInvoker finisher) {
                    // EntityRenderer.createRenderState normally performs this after extraction.
                    // Keep the separate body submission with all layers, including armor, and all animation.
                    finisher.vf$finishState(entity, state);
                    if (Counts.ON) Counts.sharedState();
                    return state;
                }
                if (Counts.ON) Counts.fallbackState();
            }
        }
        return original.call(dispatcher, entity, partial);
    }
}
