package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails;

import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.rendering.EntityTrailGroup;
import dbrighthd.elytratrails.rendering.TrailManager;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.SnapCounts;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Contrails 1.6.11 skips its count check on frames that only update trail endpoints. */
@Mixin(TrailManager.class)
public abstract class SnapCountMixin {
    @Shadow @Final private Int2ObjectMap<EntityTrailGroup> activeTrails;
    @Shadow @Final private WingTipSampler sampler;
    @Shadow private ModConfig modConfig;

    @Inject(method = "gatherPlayerTrails(Lnet/minecraft/client/Minecraft;Z)V", at = @At("RETURN"))
    private void vf$validatePlayerSnaps(Minecraft mc, boolean recording, CallbackInfo ci) {
        if (mc.level != null && modConfig != null) {
            SnapCounts.check(recording, modConfig.alwaysSnapTrail, sampler.gatheredTrailsThisFrame, activeTrails);
        }
    }
}
