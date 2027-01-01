package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout.Subpass;
import com.qb20nh.cbbg.CbbgClient;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FloatPassTest extends SelectionFixture {
    private final RenderPipeline pipeline = mock(RenderPipeline.class);

    @AfterEach
    void reset() {
        CbbgClient.enabled = false;
    }

    private static ResourcePreload.FloatPass floatPass() throws ReflectiveOperationException {
        var method = ResourcePreload.class.getDeclaredMethod("floatPass", Minecraft.class);
        method.setAccessible(true);
        // No client: this path must not look at the live picture.
        return (ResourcePreload.FloatPass) method.invoke(null, (Object) null);
    }

    @Test
    void officialCbbgAsksTheGameForThe16BitPipeline() throws ReflectiveOperationException {
        installMod("cbbg", "1.5.1+mc26.4-fabric");
        List<Subpass> asked = new ArrayList<>();
        var compiled = mock(CompiledRenderPipeline.class);
        try (var modules = mockStatic(ModuleCheck.class); var render = mockStatic(RenderSystem.class)) {
            modules.when(() -> ModuleCheck.matches("cbbg.float")).thenReturn(true);
            render.when(() -> RenderSystem.getCompiledPipelineNullable(any(), any())).thenAnswer(call -> {
                assertSame(pipeline, call.getArgument(0));
                asked.add(call.getArgument(1));
                return asked.size() == 1 ? compiled : null;
            });
            assertNull(floatPass());

            CbbgClient.enabled = true;
            var floats = floatPass();
            assertFalse(floats.warm(pipeline, RenderPassLayouts.DEPTH_ONLY.subpass(0)));
            assertTrue(asked.isEmpty());
            assertTrue(floats.warm(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0)));
            assertFalse(floats.warm(pipeline, RenderPassLayouts.COLOR_ONLY.subpass(0)));
        }
        assertEquals(List.of(GpuFormat.RGBA16_FLOAT, GpuFormat.D32_FLOAT),
                asked.get(0).renderPassLayout().attachmentFormats());
        assertEquals(List.of(GpuFormat.RGBA16_FLOAT), asked.get(1).renderPassLayout().attachmentFormats());
    }
}
