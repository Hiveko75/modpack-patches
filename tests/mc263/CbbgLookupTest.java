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
import java.util.List;
import java.util.Optional;
import org.joml.Vector4fc;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CbbgLookupTest extends SelectionFixture {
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
