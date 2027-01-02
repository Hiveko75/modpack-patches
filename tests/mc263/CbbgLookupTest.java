package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.qb20nh.cbbg.render.e;
import com.qb20nh.cbbg.render.f;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.joml.Vector4fc;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CbbgLookupTest extends SelectionFixture {
    private static final String OLD = "1.5.0+mc26.3-fabric";
    private static final String NEW = "1.5.1+mc26.3-fabric";
    /** The client and lookup classes of the published files, kept apart from the production lists. */
    private static final Map<String, Map<String, String>> PUBLISHED = Map.of(
            OLD, Map.of("com/qb20nh/cbbg/CbbgClient.class",
                    "08C22FB0E67C17CBEA29212904748ADF2EE30FD07B8794749F6E84AA2D0E45A1",
                    "com/qb20nh/cbbg/render/e.class",
                    "A73371A7BD6D6A5606624A83C94EF9F6352F184B91DB17F1ABAEF5E8CC894975"),
            NEW, Map.of("com/qb20nh/cbbg/CbbgClient.class",
                    "7419D0957C2B1F8A623609CBC37255C02B4A8490842F069C65D10381BB3AEE05",
                    "com/qb20nh/cbbg/render/f.class",
                    "581706CFA4E889F3F3FC14C70280F13CD7AD2224C89D737CC1AD9D025FFF8330"));

    @Test
    void selectsThePublishedLookupForEachVersionWithoutTerrainOrBulk() throws ReflectiveOperationException {
        option("terrainPipelines", false);
        option("cbbgAll", false);
        for (String version : List.of("1.5.0+mc26.3-fabric", "1.5.1+mc26.3-fabric")) {
            installMod("cbbg", version);
            assertFalse(PerformanceOptions.read().floatPass());
            assertTrue(CbbgLookup.supported(), version);
            Class<?> expected = version.startsWith("1.5.0+") ? e.class : f.class;
            assertEquals(expected.getMethod("a", CompiledRenderPipeline.class, List.class), CbbgLookup.find());
            rejected.add("cbbg");
            assertFalse(CbbgLookup.supported(), version);
            rejected.clear();
        }
    }

    @Test
    void aKnownLabelAloneCannotEnableFloatPreparation() {
        useRealChecks();
        for (String version : List.of("1.5.0+mc26.3-fabric", "1.5.1+mc26.3-fabric")) {
            installMod("cbbg", version);
            assertFalse(CbbgLookup.supported(), version);
        }
    }

    @Test
    void eachVersionIsCheckedAgainstItsOwnClasses() {
        useRealChecks();
        assertTrue(recognized(OLD, OLD));
        assertTrue(recognized(NEW, NEW));
        assertFalse(recognized(OLD, NEW));
        assertFalse(recognized(NEW, OLD));
        assertFalse(recognized("1.5.2+mc26.3-fabric", NEW));
    }

    private boolean recognized(String label, String file) {
        installMod("cbbg", label);
        try (var checks = mockStatic(PerformanceChecks.class, call -> {
            if (!label.equals(call.getArgument(1))) return false;
            String[] pins = (String[]) call.getRawArguments()[2];
            var hashes = new HashMap<String, String>();
            for (int i = 0; i < pins.length; i += 2) hashes.put(pins[i], pins[i + 1]);
            return hashes.entrySet().containsAll(PUBLISHED.get(file).entrySet());
        })) {
            return CbbgLookup.supported();
        }
    }

    @Test
    void anUnknownVersionIsReportedWithTheKnownOnes() {
        useRealChecks();
        option("terrainPipelines", true);
        installMod("cbbg", "1.5.2+mc26.3-fabric");
        try (var checks = mockStatic(PerformanceChecks.class, call -> {
            if ("flag".equals(call.getMethod().getName())) return call.callRealMethod();
            return !"cbbg".equals(call.getArgument(0));
        })) {
            var plan = PerformanceOptions.read();
            assertTrue(plan.terrain());
            assertFalse(plan.floatPass());
            // The real method writes the warning.
            checks.verify(() -> PerformanceChecks.matches("cbbg", Set.of(OLD, NEW)));
        }
    }

    private static List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> floatTarget() {
        var texture = mock(GpuTexture.class);
        var view = mock(GpuTextureView.class);
        when(view.texture()).thenReturn(texture);
        when(texture.getFormat()).thenReturn(GpuFormat.RGBA16_FLOAT);
        return List.of(new RenderPassDescriptor.Attachment<>(view, Optional.empty()));
    }

    @Test
    void resolvesTheCurrentBaseAndAttachmentAgainAfterCacheReplacement() {
        installMod("cbbg", "1.5.1+mc26.3-fabric");
        var key = mock(RenderPipeline.class);
        var original = mock(CompiledRenderPipeline.class);
        var replacement = mock(CompiledRenderPipeline.class);
        var variant = mock(CompiledRenderPipeline.class);
        var nextVariant = mock(CompiledRenderPipeline.class);
        var first = floatTarget();
        var second = floatTarget();
        try (var render = mockStatic(RenderSystem.class); var lookup = mockStatic(f.class)) {
            render.when(() -> RenderSystem.getCompiledPipelineNullable(key))
                    .thenReturn(original, original, replacement, replacement);
            lookup.when(() -> f.a(original, first)).thenReturn(variant);
            lookup.when(() -> f.a(original, second)).thenReturn(variant);
            lookup.when(() -> f.a(replacement, second)).thenReturn(nextVariant, replacement);
            assertTrue(ResourcePreload.warm("first", key, first));
            assertTrue(ResourcePreload.warm("same format", key, second));
            assertTrue(ResourcePreload.warm("reload", key, second));
            assertFalse(ResourcePreload.warm("no swap", key, second));
            lookup.verify(() -> f.a(original, first));
            lookup.verify(() -> f.a(original, second));
            lookup.verify(() -> f.a(replacement, second), times(2));
        }
    }
}
