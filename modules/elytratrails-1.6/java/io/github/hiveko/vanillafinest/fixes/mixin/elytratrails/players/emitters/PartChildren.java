package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(ModelPart.class)
public interface PartChildren {
    @Accessor("children")
    Map<String, ModelPart> vf$children();
}
