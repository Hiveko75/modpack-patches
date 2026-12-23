package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.extract;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dbrighthd.elytratrails.rendering.TrailManager;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.SharedState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TrailManager.class)
public abstract class PassMixin {
    @WrapMethod(method = "gatherPlayerTrails")
    private void vf$privatePass(Minecraft mc, boolean recording, Operation<Void> original) {
        var scope = SharedState.LOCAL.get();
        scope.extraction.clear();
        scope.depth++;
        try {
            original.call(mc, recording);
        } finally {
            scope.extraction.clear();
            scope.depth--;
        }
    }
}
