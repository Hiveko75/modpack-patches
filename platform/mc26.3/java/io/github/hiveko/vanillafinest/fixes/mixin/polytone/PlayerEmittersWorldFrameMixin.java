package io.github.hiveko.vanillafinest.fixes.mixin.polytone;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Polytone entity emitters without a bone on the local player (26.3, Polytone 26.3-6.9.x).
 *
 * <p>Polytone has two ways to place an entity emitter. While the entity's model is drawn
 * ({@code EntityModifier.gatherParticleSpawns}), the emitter's x/y/z are taken in the model's space, so they turn
 * with the body and are flipped like the model, even when the emitter names no bone. When the model is not drawn
 * (the local player in first person, {@code gatherParticleSpawnsWithoutModel}), they are world directions from the
 * entity's position. The local player's model is drawn in third person, in an Iris shader pack's shadow pass and in
 * the inventory, so the same emitter pointed different ways depending on that. The Atmosphere dust that starts
 * upwind and ahead of a moving player went the wrong way with shaders or in third person.
 *
 * <p>For the local player, emitters that name no bone get the same world frame as without a model (a plain
 * translation to the entity's position). Emitters on a bone and all other entities are left as Polytone does them.
 */
@Mixin(targets = "net.mehvahdjukaar.polytone.content.entity.EntityModifier", remap = false)
public abstract class PlayerEmittersWorldFrameMixin {
    @Unique
    private static final Logger VANILLA_FINEST$LOGGER = LoggerFactory.getLogger("Modpack Patches");
    @Unique
    private static Method vanillaFinest$getId;
    @Unique
    private static Method vanillaFinest$emitter;
    @Unique
    private static Method vanillaFinest$bone;
    @Unique
    private static Constructor<?> vanillaFinest$record;
    @Unique
    private static boolean vanillaFinest$failed;
    @Unique
    private static boolean vanillaFinest$logged;

    @Inject(method = "gatherParticleSpawns(Lnet/minecraft/client/model/Model;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/entity/EntityRenderer;Lnet/minecraft/world/phys/Vec3;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void vanillaFinest$worldFrameForPlayer(Model<?> model, PoseStack poseStack, EntityRenderState state,
                                                   EntityRenderer<?, ?> renderer, Vec3 camera,
                                                   CallbackInfoReturnable<List<Object>> cir) {
        if (vanillaFinest$failed || state == null || state.entityType != EntityTypes.PLAYER) return;
        List<Object> records = cir.getReturnValue();
        if (records == null || records.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        try {
            if (vanillaFinest$getId == null) {
                ClassLoader loader = PlayerEmittersWorldFrameMixin.class.getClassLoader();
                Class<?> withId = Class.forName("net.mehvahdjukaar.polytone.content.entity.IRenderStateWithId", true, loader);
                Class<?> record = Class.forName("net.mehvahdjukaar.polytone.content.entity.ParticleSpawnRecord", true, loader);
                Class<?> emitter = Class.forName("net.mehvahdjukaar.polytone.content.entity.EntityParticleEmitter", true, loader);
                vanillaFinest$emitter = record.getMethod("emitter");
                vanillaFinest$bone = emitter.getMethod("bone");
                vanillaFinest$record = record.getConstructor(org.joml.Matrix4fc.class, emitter);
                vanillaFinest$getId = withId.getMethod("polytone$getId");
            }
            Object id = vanillaFinest$getId.invoke(state);
            if (!(id instanceof Integer i) || i != mc.player.getId()) return;
            List<Object> out = vf$worldEmitters(records, state);
            if (out != null) {
                if (!vanillaFinest$logged) {
                    vanillaFinest$logged = true;
                    VANILLA_FINEST$LOGGER.info("Polytone player emitters: emitters without a bone keep the world frame while the player's model is drawn");
                }
                cir.setReturnValue(out);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            vanillaFinest$failed = true;
            VANILLA_FINEST$LOGGER.warn("Polytone player emitters fix turned itself off: {}", e.toString());
        }
    }

    @Unique
    private static List<Object> vf$worldEmitters(List<Object> records, EntityRenderState state) throws ReflectiveOperationException {
        List<Object> out = null;
        for (int n = 0; n < records.size(); n++) {
            Object rec = records.get(n);
            Object emitter = vanillaFinest$emitter.invoke(rec);
            Object bone = vanillaFinest$bone.invoke(emitter);
            if (!(bone instanceof String s) || !s.isEmpty()) continue;
            if (out == null) out = new ArrayList<>(records);
            // the same frame Polytone builds without a model: a translation to the entity's position
            PoseStack world = new PoseStack();
            world.translate(state.x, state.y, state.z);
            out.set(n, vanillaFinest$record.newInstance(new Matrix4f(world.last().pose()), emitter));
        }
        return out;
    }
}
