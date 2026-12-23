package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.wing;

import io.github.hiveko.vanillafinest.fixes.elytratrails.players.WingCopy;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;

/** Keep injected fields, too. Never pass the world's own avatar to a second submission. */
@Mixin(AvatarRenderState.class)
public abstract class AvatarCopyMixin extends HumanoidRenderState implements WingCopy, Cloneable {
    @Override public AvatarRenderState vf$copyForWing() {
        try {
            return (AvatarRenderState) super.clone();
        } catch (CloneNotSupportedException impossible) {
            return null;
        }
    }
}
