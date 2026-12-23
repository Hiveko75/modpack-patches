package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.wing;

import java.util.List;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityRenderState.class)
public interface ShadowList {
    // Only on the private copy. Contrails normally extracts without finalizing shadows.
    @Mutable @Accessor("shadowPieces")
    void vf$privateShadows(List<?> pieces);
}
