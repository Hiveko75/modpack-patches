package io.github.hiveko.vanillafinest.fixes.mixin.polytone;

import java.lang.reflect.Method;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.EntityTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Polytone entity emitters on the local player in first person (26.3, Polytone 26.3-6.9.x).
 *
 * <p>Polytone takes an entity emitter's spawn frame from the entity's model while the model is drawn
 * ({@code EntityModifiersManager.onEntityRender}), so the emitter's x/y/z are in the model's space: turned with the
 * body and flipped like the model. In first person the player's model is not drawn, and Polytone's tick uses a plain
 * world frame for the player instead, but only when no model frame was recorded in that tick. With an Iris shader
 * pack the player's model is drawn in the shadow pass, so a model frame is recorded every tick and replaces the world
 * frame. Emitters written in world directions (the Atmosphere dust that starts upwind and ahead of a moving player)
 * then point the wrong way, by how the body is turned. This skips the model frame for the local player while the
 * camera is in first person, so the player's emitters behave the same with and without shaders. Third person is
 * left as Polytone does it.
 */
@Mixin(targets = "net.mehvahdjukaar.polytone.content.entity.EntityModifiersManager", remap = false)
public abstract class PlayerEmittersFirstPersonMixin {
    @Unique
    private static final Logger VANILLA_FINEST$LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");
    @Unique
    private static Method vanillaFinest$getId;
    @Unique
    private static boolean vanillaFinest$failed;
    @Unique
    private static boolean vanillaFinest$logged;

    @Inject(method = "onEntityRender(Lnet/minecraft/client/model/Model;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)V",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void vanillaFinest$noModelFrameInFirstPerson(Model<?> model, PoseStack poseStack, EntityRenderState state,
                                                         CallbackInfo ci) {
        if (vanillaFinest$failed || state == null || state.entityType != EntityTypes.PLAYER) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;
        try {
            Method getId = vanillaFinest$getId;
            if (getId == null) {
                getId = Class.forName("net.mehvahdjukaar.polytone.content.entity.IRenderStateWithId", true,
                        PlayerEmittersFirstPersonMixin.class.getClassLoader()).getMethod("polytone$getId");
                vanillaFinest$getId = getId;
            }
            Object id = getId.invoke(state);
            if (id instanceof Integer i && i == mc.player.getId()) {
                if (!vanillaFinest$logged) {
                    vanillaFinest$logged = true;
                    VANILLA_FINEST$LOGGER.info("Polytone player emitters: first person keeps the world frame (model drawn while not seen, e.g. a shader shadow pass)");
                }
                ci.cancel();
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            vanillaFinest$failed = true;
            VANILLA_FINEST$LOGGER.warn("Polytone player emitters fix turned itself off: {}", e.toString());
        }
    }
}
