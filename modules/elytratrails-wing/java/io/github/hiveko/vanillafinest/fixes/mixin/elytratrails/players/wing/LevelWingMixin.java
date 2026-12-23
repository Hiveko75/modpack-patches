package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.wing;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.WingReuse;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelExtractor.class)
public abstract class LevelWingMixin {
    @WrapMethod(method = "extract")
    private void vf$wingFrame(DeltaTracker delta, Camera camera, float partial, Operation<Void> original) {
        var frame = WingReuse.FRAME.get();
        frame.enter();
        try {
            original.call(delta, camera, partial);
        } finally {
            frame.leave();
        }
    }

    // Only the dedicated local player extraction. No scan or hook on every nearby entity.
    @WrapOperation(method = "extractPlayerState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"), allow = 1)
    private EntityRenderState vf$rememberWing(LevelExtractor owner, Entity player, float partial,
                                               Operation<EntityRenderState> original) {
        EntityRenderState state = original.call(owner, player, partial);
        if (player.getClass() == LocalPlayer.class && state instanceof AvatarRenderState avatar
                && avatar.isFallFlying && player.isAlive()) {
            Minecraft mc = Minecraft.getInstance();
            if (player == mc.player && player.level() == mc.level && mc.getCameraEntity() == player) {
                WingReuse.FRAME.get().offer(mc.level, player, mc.getEntityRenderDispatcher().getRenderer(player),
                        partial, avatar);
            }
        }
        return state;
    }
}
