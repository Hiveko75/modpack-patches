package io.github.hiveko.vanillafinest.fixes.elytratrails;

import dbrighthd.elytratrails.config.ModConfig;
import io.github.hiveko.vanillafinest.fixes.CbbgLookup;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.irisshaders.iris.Iris;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TrailWarmUpTest {
    private static ModConfig translucent() {
        var config = new ModConfig();
        config.enableAllTrails = true;
        var local = config.clientPlayerConfig;
        local.enableTrail = true;
        local.translucentTrails = true;
        local.wireframeTrails = false;
        local.glowingTrails = false;
        return config;
    }

    @Test
    void requiresEnabledTrailsAndALocalProfile() {
        assertFalse(TrailWarmUp.usesTranslucentTrails(null));
        var config = translucent();
        assertTrue(TrailWarmUp.usesTranslucentTrails(config));
        config.enableAllTrails = false;
        assertFalse(TrailWarmUp.usesTranslucentTrails(config));
        config.enableAllTrails = true;
        config.clientPlayerConfig = null;
        assertFalse(TrailWarmUp.usesTranslucentTrails(config));
    }

    @Test
    void excludesDisabledOpaqueWireframeAndGlowingTrailsIndependently() {
        var config = translucent();
        var local = config.clientPlayerConfig;
        local.enableTrail = false;
        assertFalse(TrailWarmUp.usesTranslucentTrails(config));
        local.enableTrail = true;
        local.translucentTrails = false;
        assertFalse(TrailWarmUp.usesTranslucentTrails(config));
        local.translucentTrails = true;
        local.wireframeTrails = true;
        assertFalse(TrailWarmUp.usesTranslucentTrails(config));
        local.wireframeTrails = false;
        local.glowingTrails = true;
        assertFalse(TrailWarmUp.usesTranslucentTrails(config));
        local.glowingTrails = false;
        assertTrue(TrailWarmUp.usesTranslucentTrails(config));
    }

    @Test
    void skipsForLoadedOrUnrecognizedShaderPackState() throws ReflectiveOperationException {
        var loader = mock(FabricLoader.class);
        try (var fabric = mockStatic(FabricLoader.class); var iris = mockStatic(Iris.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            assertFalse(TrailWarmUp.shaderPackLoaded());
            iris.verifyNoInteractions();
            when(loader.isModLoaded("iris")).thenReturn(true);
            iris.when(Iris::getCurrentPack).thenReturn(Optional.empty(), Optional.of("pack"), "unknown");
            assertFalse(TrailWarmUp.shaderPackLoaded());
            assertTrue(TrailWarmUp.shaderPackLoaded());
            assertTrue(TrailWarmUp.shaderPackLoaded());
        }
    }

    @Test
    void floatWarmUpRequiresAKnownCbbgVersion() {
        var loader = mock(FabricLoader.class);
        var mod = mock(ModContainer.class);
        var metadata = mock(ModMetadata.class);
        var version = mock(Version.class);
        when(mod.getMetadata()).thenReturn(metadata);
        when(metadata.getVersion()).thenReturn(version);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            assertFalse(CbbgLookup.supported());
            assertThrows(ClassNotFoundException.class, CbbgLookup::find);
            when(loader.getModContainer("cbbg")).thenReturn(Optional.of(mod));
            for (String unknown : new String[] {"1.5.0+mc26.4-fabric", "1.5.1+mc26.2-fabric", "1.5.2+mc26.3-fabric"}) {
                when(version.getFriendlyString()).thenReturn(unknown);
                assertFalse(CbbgLookup.supported(), unknown);
                assertThrows(ClassNotFoundException.class, CbbgLookup::find);
            }
            for (String known : CbbgLookup.versions()) {
                when(version.getFriendlyString()).thenReturn(known);
                assertTrue(CbbgLookup.supported(), known);
            }
        }
    }
}
