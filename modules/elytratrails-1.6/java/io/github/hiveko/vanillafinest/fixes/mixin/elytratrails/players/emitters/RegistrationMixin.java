package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters;

import dbrighthd.elytratrails.compat.emf.EmfTrailSpawnerRegistry;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.BodyModels;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EmfTrailSpawnerRegistry.class)
public abstract class RegistrationMixin {
    @Inject(method = "onEmfRootRegistered", at = @At("RETURN"))
    private static void vf$register(String type, ModelPart root, CallbackInfo ci) {
        // Other names and layers are learned lazily from their actual animated roots.
        if (type != null && (type.equals("player") || type.endsWith(".player"))) BodyModels.empty(root);
    }

    @Inject(method = "onResourceReload", at = @At("HEAD"))
    private static void vf$reload(CallbackInfo ci) {
        BodyModels.reload();
    }
}
