package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import dbrighthd.elytratrails.config.pack.ResolvedTrailSettings;
import dbrighthd.elytratrails.network.PlayerConfig;

public final class TrailSettings {
    private static final ReloadableCache<PlayerRules.Settings<PlayerConfig, ResolvedTrailSettings>> CACHE =
            new ReloadableCache<>(PlayerRules.Settings::new);

    private TrailSettings() {}

    public static PlayerRules.Settings<PlayerConfig, ResolvedTrailSettings> current() {
        return CACHE.get();
    }

    public static void reload() {
        CACHE.invalidate();
    }
}
