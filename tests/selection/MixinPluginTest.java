package io.github.hiveko.vanillafinest.fixes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MixinPluginTest {
    @TempDir Path config;

    private Set<String> select(String version, Properties properties) {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        try (var fabric = mockStatic(FabricLoader.class); var modules = mockStatic(ModuleCheck.class, CALLS_REAL_METHODS)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            modules.when(() -> ModuleCheck.installedVersion("elytratrails")).thenReturn(version);
            return MixinPlugin.TrialSelector.read(properties);
        }
    }

    @Test
    void selectorNormalizesInputAndExplicitFalseOverridesFile() throws IOException {
        var props = new Properties();
        var file = config.resolve("contrails-test.txt");
        assertEquals(Set.of(), select("1.6.12", props));
        for (String mode : new String[]{"baseline", "unknown", "wing+flight"}) {
            Files.writeString(file, mode);
            assertEquals(Set.of(), select("1.6.12", props));
        }
        Files.writeString(file, "\uFEFF WiNg \n");
        assertEquals(Set.of("wing"), select("1.6.12+fabric", props));
        assertEquals(Set.of(), select("1.6.91", props));
        props.setProperty("vf.players.flight", "false");
        assertEquals(Set.of(), select("1.6.12", props));
    }

    @Test
    void filtersBeforeResolvingWingConflictAndStats() {
        var props = new Properties();
        for (String mode : new String[]{"wing", "extract", "settings", "snap", "stats"}) {
            props.setProperty("vf.players." + mode, "TRUE");
        }
        for (String version : new String[]{"1.6.11", "1.6.12-26.4", "1.6.13-26.4.1"}) {
            assertEquals(Set.of("wing", "settings", "snap", "stats"), select(version, props));
        }
        assertEquals(Set.of("settings"), select("1.6.14-26.4.1", props));
        assertEquals(Set.of("extract", "settings", "snap", "stats"), select("1.6.9", props));
        assertEquals(Set.of("settings", "snap"), select("1.5.1", props));
        assertEquals(Set.of("settings"), select("unknown", props));
    }

    @Test
    void incompatibleEssentialBridgeSkipsTrialBeforeModuleSelection() {
        var loader = mock(FabricLoader.class);
        when(loader.isModLoaded("essential_emf_compat")).thenReturn(true);
        when(loader.isModLoaded("essential-container")).thenReturn(true);
        try (var fabric = mockStatic(FabricLoader.class); var modules = mockStatic(ModuleCheck.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            modules.when(() -> ModuleCheck.installedVersion("elytratrails")).thenReturn("1.6.9");
            modules.when(() -> ModuleCheck.numberPart("1.6.9")).thenReturn("1.6.9");
            var plugin = new MixinPlugin();
            String wing = "x.mixin.elytratrails.players.wing.CopyMixin";
            assertFalse(plugin.shouldApplyMixin("target", wing));
            modules.verify(() -> ModuleCheck.matches("elytratrails.players"), never());
            when(loader.isModLoaded("essential-container")).thenReturn(false);
            assertFalse(plugin.shouldApplyMixin("target", wing));
            modules.verify(() -> ModuleCheck.matches("elytratrails.players"));
        }
    }

    @Test
    void routesSpecialCasesAndDefersToOwners() {
        var plugin = new MixinPlugin();
        assertTrue(plugin.getMixins().isEmpty());
        var loader = mock(FabricLoader.class);
        try (var fabric = mockStatic(FabricLoader.class); var modules = mockStatic(ModuleCheck.class);
             var owners = mockStatic(PatchOwners.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            assertTrue(plugin.shouldApplyMixin("target", "x.mixin.other.Mixin"));
            assertFalse(plugin.shouldApplyMixin("target", "x.mixin.esm.Search"));
            modules.when(() -> ModuleCheck.matches("extremesoundmuffler")).thenReturn(true);
            assertTrue(plugin.shouldApplyMixin("target", "x.mixin.esm.Search"));
            modules.when(() -> ModuleCheck.matches("flashback")).thenReturn(true);
            String replay = "x.mixin.flashback.Replay";
            assertTrue(plugin.shouldApplyMixin("target", replay));
            when(loader.isModLoaded("flashback-settings")).thenReturn(true);
            assertFalse(plugin.shouldApplyMixin("target", replay));
            modules.when(() -> ModuleCheck.matches("touch_n_motion")).thenReturn(true);
            String motion = "x.mixin.touchnmotion.Startup";
            assertTrue(plugin.shouldApplyMixin("target", motion));
            owners.when(PatchOwners::motion).thenReturn(true);
            assertFalse(plugin.shouldApplyMixin("target", motion));
        }
        assertEquals("sodium.weather", MixinPlugin.moduleKey("x.mixin.weather.SodiumWeatherRangeMixin"));
        assertEquals("sodium.quadnames", MixinPlugin.moduleKey("x.mixin.sodium.QuadGetterNamesMixin"));
    }
}
