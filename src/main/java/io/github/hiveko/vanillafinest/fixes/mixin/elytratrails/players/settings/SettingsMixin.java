package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.settings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.config.pack.ResolvedTrailSettings;
import dbrighthd.elytratrails.network.PlayerConfig;
import dbrighthd.elytratrails.rendering.TrailManager;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.PlayerRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrailManager.class)
public abstract class SettingsMixin {
    @Unique private static final ThreadLocal<PlayerRules.Settings<PlayerConfig, ResolvedTrailSettings>> vf$resolved =
            ThreadLocal.withInitial(PlayerRules.Settings::new);

    @WrapOperation(method = "getConfigFromPlayerId", at = @At(value = "INVOKE",
            target = "Ldbrighthd/elytratrails/config/pack/TrailPackConfigManager;resolveFromPlayerConfig(Ldbrighthd/elytratrails/network/PlayerConfig;)Ldbrighthd/elytratrails/config/pack/ResolvedTrailSettings;"), allow = 1)
    private static ResolvedTrailSettings vf$resolve(PlayerConfig config, Operation<ResolvedTrailSettings> original) {
        // ClientPlayerConfigStore still chooses the live local, remote or replay config on every call.
        var cache = vf$resolved.get();
        var result = cache.get(config);
        if (result != null) {
            if (Counts.ON) Counts.hits++;
            return result;
        }
        if (Counts.ON) Counts.misses++;
        result = original.call(config);
        cache.put(config, result);
        return result;
    }
}
