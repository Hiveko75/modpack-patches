package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.BodyModels;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(WingTipSampler.class)
public abstract class SearchMixin {
    // At this call site only isEmpty() is consumed. The original variant and point lookup remains intact.
    @WrapOperation(method = "extractEntityRenderState", at = @At(value = "INVOKE",
            target = "Ldbrighthd/elytratrails/compat/emf/EmfWingTipHooks;findAllSpawnerPathsGeneric(Lnet/minecraft/client/model/geom/ModelPart;)Ljava/util/List;"), allow = 1)
    private List<?> vf$checkTree(ModelPart root, Operation<List<?>> original, Entity entity, float partial) {
        if (entity instanceof Avatar) {
            if (BodyModels.empty(root)) {
                if (Counts.ON) Counts.emptyTree();
                return List.of();
            }
            if (Counts.ON) Counts.liveSearch();
        }
        return original.call(root);
    }
}
