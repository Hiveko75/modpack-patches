package com.qendolin.betterclouds.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;

/** Reflective surface for the isolated client tick tests. */
public final class ConfigManager {
    private ConfigManager() {}

    public static boolean isInitialized() { return false; }
    public static Config instance() { throw new IllegalStateException("Clouds unavailable"); }
    public static ConfigClassHandler handler() { throw new IllegalStateException("Handler unavailable"); }
}
