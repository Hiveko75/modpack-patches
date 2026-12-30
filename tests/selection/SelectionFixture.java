package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Each test owns a Fabric installation and a temporary settings directory. */
abstract class SelectionFixture {
    @TempDir Path config;
    final FabricLoader loader = mock(FabricLoader.class);
    private MockedStatic<FabricLoader> fabric;
    private MockedStatic<PerformanceChecks> checks;
    final Set<String> rejected = new HashSet<>();

    @BeforeEach
    void install() {
        fabric = mockStatic(FabricLoader.class);
        fabric.when(FabricLoader::getInstance).thenReturn(loader);
        when(loader.getConfigDir()).thenReturn(config);
        installMod("minecraft", PerformancePins.GAME);
        installMod("asyncparticles", PerformancePins.ASYNC_VERSIONS.iterator().next());
        // Exercise real settings and selection. Only class recognition is synthetic here.
        checks = mockStatic(PerformanceChecks.class, call -> switch (call.getMethod().getName()) {
            case "flag" -> call.callRealMethod();
            case "matches", "matchesEither" -> !rejected.contains(call.getArgument(0));
            default -> throw new AssertionError(call.getMethod());
        });
        // Initialize the process-wide startup snapshot before any scenario changes settings.
        assertTrue(PerformanceOptions.ACTIVE.flightClasses());
    }

    @AfterEach
    void close() {
        if (checks != null) checks.closeOnDemand();
        if (fabric != null) fabric.close();
    }

    void useRealChecks() {
        checks.close();
    }

    ModContainer installMod(String id, String version) {
        var mod = mock(ModContainer.class);
        var metadata = mock(ModMetadata.class);
        var installed = mock(Version.class);
        when(installed.getFriendlyString()).thenReturn(version);
        when(metadata.getVersion()).thenReturn(installed);
        when(mod.getMetadata()).thenReturn(metadata);
        when(loader.getModContainer(id)).thenReturn(Optional.of(mod));
        when(loader.isModLoaded(id)).thenReturn(true);
        return mod;
    }

    static void option(String name, boolean value) {
        FixesSettings.set("performance." + name, Boolean.toString(value));
    }

    PerformancePlugin start() {
        var plugin = new PerformancePlugin();
        plugin.onLoad("io.github.hiveko.vanillafinest.fixes.mixin.performance");
        return plugin;
    }

    static void expect(PerformancePlugin plugin, boolean enabled, String... names) {
        for (String name : names) {
            assertEquals(enabled, plugin.shouldApplyMixin("target",
                    "io.github.hiveko.vanillafinest.fixes.mixin.performance." + name), name);
        }
    }
}
