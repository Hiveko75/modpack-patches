package io.github.hiveko.vanillafinest.fixes.elytratrails;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;

/**
 * An on/off line in config/vanilla-finest-fixes.properties for comparing with and without one saving of the
 * Elytra Contrails module. On unless the line says false; read again at most once a second, so an edit by hand
 * counts without a restart.
 */
final class SettingSwitch {
    private static final long RECHECK_MS = 1000;

    private final String key;
    private long checkedAt = -RECHECK_MS;
    private boolean on = true;

    SettingSwitch(String key) {
        this.key = key;
    }

    boolean on() {
        long now = TrailSkip.now();
        if (now - checkedAt >= RECHECK_MS) {
            checkedAt = now;
            on = !"false".equalsIgnoreCase(FixesSettings.get(key, "true").trim());
        }
        return on;
    }
}
