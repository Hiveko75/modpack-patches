package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.extract;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EntityRenderer.class)
public interface FinalizeInvoker {
    @Invoker("finalizeRenderState")
    void vf$finishState(Entity entity, EntityRenderState state);
}
