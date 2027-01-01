package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import net.minecraft.client.renderer.RenderPassLayouts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class FloatLayoutsTest {
    /** Built attachment by attachment, as CBBG 1.5.1 does for a pass to its 16-bit picture. */
    private static RenderPassLayout drawn(RenderPassLayout original) {
        var builder = RenderPassLayout.builder(original.name());
        var attachments = original.attachmentFormats().stream()
                .map(format -> builder.withAttachment(format == GpuFormat.RGBA8_UNORM ? GpuFormat.RGBA16_FLOAT : format))
                .toList();
        for (var source : original.subpasses()) {
            var pass = builder.withSubpass(source.name());
            for (int slot = 0; slot < source.colorAttachments().size(); slot++)
                pass.withColorAttachment(attachments.get(source.colorAttachments().getByte(slot)), slot);
            if (source.depthStencilAttachment() >= 0)
                pass.withDepthAttachment(attachments.get(source.depthStencilAttachment()));
        }
        return builder.build();
    }

    @Test
    void preparedPassFindsTheSameCacheEntryAsTheDraw() {
        var pipeline = mock(RenderPipeline.class);
        var other = mock(RenderPipeline.class);
        for (var layout : new RenderPassLayout[]{RenderPassLayouts.COLOR_ONLY, RenderPassLayouts.COLOR_DEPTH}) {
            var base = layout.subpass(0);
            var prepared = FloatLayouts.of(base);
            var active = drawn(layout).subpass(0);
            assertNotSame(active, prepared);
            var key = new PipelineCache.Key(pipeline, prepared);
            assertEquals(new PipelineCache.Key(pipeline, active), key);
            assertEquals(new PipelineCache.Key(pipeline, active).hashCode(), key.hashCode());
            assertNotEquals(new PipelineCache.Key(pipeline, base), key);
            assertNotEquals(new PipelineCache.Key(other, active), key);
        }
        assertNotEquals(FloatLayouts.of(RenderPassLayouts.COLOR_ONLY.subpass(0)),
                FloatLayouts.of(RenderPassLayouts.COLOR_DEPTH.subpass(0)));
    }

    @Test
    void otherLayoutsAreLeftAlone() {
        assertNull(FloatLayouts.of(RenderPassLayouts.DEPTH_ONLY.subpass(0)));
        assertNull(FloatLayouts.of(RenderPassLayouts.WATER_MASK.subpass(0)));
        for (var pass : RenderPassLayouts.OIT.subpasses()) assertNull(FloatLayouts.of(pass));
        assertNull(FloatLayouts.of(drawn(RenderPassLayouts.COLOR_DEPTH).subpass(0)));
    }
}
