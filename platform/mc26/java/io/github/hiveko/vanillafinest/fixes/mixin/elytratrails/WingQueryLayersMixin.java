package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.hiveko.vanillafinest.fixes.elytratrails.WingQuery;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Elytra Contrails (1.5.1 and 1.6.x: 26.1.2 to 26.4): in the mod's private draw of a flying player, the layer loop runs without the
 * game's armor layer ({@link WingQuery}). The game reads its list of layers twice in this method: once to see
 * whether there are any, then for the loop. Only the list the loop uses is exchanged, and only while the wing
 * query is drawing that very render state; the renderer's own list is never changed. For every other entity
 * and every draw on screen this is one comparison.
 *
 * <p>Applied only with Elytra Contrails in a version the module was made for. require = 0: if the game's
 * method changes, only this saving is lost.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class WingQueryLayersMixin {
    @ModifyExpressionValue(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;layers:Ljava/util/List;", ordinal = 1),
            require = 0, allow = 1)
    private List<?> vanillaFinest$wingQueryLayers(List<?> layers, LivingEntityRenderState state) {
        return WingQuery.layers(layers, state);
    }
}
