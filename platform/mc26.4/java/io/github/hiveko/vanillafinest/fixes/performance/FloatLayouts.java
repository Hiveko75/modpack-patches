package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout.Subpass;
import net.minecraft.client.renderer.RenderPassLayouts;

/**
 * 16-bit copies of the game's two plain colour layouts, for CBBG 1.5.1, which has no warm-up call for other mods.
 *
 * <p>CBBG replaces the 8-bit colour format of these layouts when a pass draws into its 16-bit main picture. The game
 * compares layouts by their formats and attachments, not by object, and its pipeline cache uses that comparison. So
 * a pipeline prepared for a copy from here is the one CBBG's own layout finds at the first draw.
 */
final class FloatLayouts {
    private static final RenderPassLayout COLOR_ONLY = copy(RenderPassLayouts.COLOR_ONLY);
    private static final RenderPassLayout COLOR_DEPTH = copy(RenderPassLayouts.COLOR_DEPTH);

    private FloatLayouts() {}

    /** The 16-bit counterpart of a pass, or null for any other layout. */
    static Subpass of(Subpass base) {
        var layout = base.renderPassLayout();
        RenderPassLayout copy = layout == RenderPassLayouts.COLOR_ONLY ? COLOR_ONLY
                : layout == RenderPassLayouts.COLOR_DEPTH ? COLOR_DEPTH : null;
        return copy == null ? null : copy.subpass(base.index());
    }

    // The game builds both with this factory: the colour first, then the optional depth.
    private static RenderPassLayout copy(RenderPassLayout original) {
        var formats = original.attachmentFormats();
        if (formats.getFirst() != GpuFormat.RGBA8_UNORM) return null;
        return RenderPassLayout.simple(original.name(), GpuFormat.RGBA16_FLOAT,
                formats.subList(1, formats.size()).toArray(GpuFormat[]::new));
    }
}
