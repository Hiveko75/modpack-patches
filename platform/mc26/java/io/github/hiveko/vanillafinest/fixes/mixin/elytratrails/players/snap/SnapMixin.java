package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.snap;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.config.pack.ResolvedTrailSettings;
import dbrighthd.elytratrails.rendering.PlayerSpeedData;
import dbrighthd.elytratrails.rendering.TrailManager;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.PlayerRules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.List;

@Mixin(TrailManager.class)
public abstract class SnapMixin {
    // The only read of this local constructs Trail.Point after the recording guard.
    @Unique private static final PlayerSpeedData vf$unused = new PlayerSpeedData(0, 0, false);

    @WrapOperation(method = "gatherPlayerTrails", at = @At(value = "INVOKE",
            target = "Ldbrighthd/elytratrails/rendering/TrailManager;getPlayerSpeedData(Lnet/minecraft/world/entity/LivingEntity;Ldbrighthd/elytratrails/config/pack/ResolvedTrailSettings;)Ldbrighthd/elytratrails/rendering/PlayerSpeedData;"), allow = 1)
    private PlayerSpeedData vf$pointData(TrailManager manager, LivingEntity player, ResolvedTrailSettings settings,
                                         Operation<PlayerSpeedData> original, Minecraft mc, boolean recording) {
        if (PlayerRules.needsPointData(recording)) return original.call(manager, player, settings);
        if (Counts.ON) Counts.skippedSpeed();
        return vf$unused;
    }

    // The sampler has already written the live endpoints. This private copy is consumed only by recording.
    @WrapOperation(method = "gatherPlayerTrails", at = @At(value = "INVOKE",
            target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"), allow = 1)
    private boolean vf$appendForPoints(List<?> list, Collection<?> body, Operation<Boolean> original,
                                       Minecraft mc, boolean recording) {
        return PlayerRules.needsPointData(recording) && original.call(list, body);
    }
}
