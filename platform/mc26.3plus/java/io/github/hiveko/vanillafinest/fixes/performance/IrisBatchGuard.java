package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Map;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import net.caffeinemc.mods.sodium.client.gpu.device.batch.MultiDrawBatch;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;

/** Render-thread state, confined to a single leftward or rightward operation. */
public final class IrisBatchGuard {
    // Only the verified render thread can enter. Publish ownership for the
    // duration of one operation, never a renderer, region or world.
    private static final IrisBatchGuard STATE = new IrisBatchGuard();
    private static volatile Thread owner;
    private int depth;
    private Object region, active, regular, shadow;
    private boolean shadowView;
    private IrisBatchGuard() {}

    public static IrisBatchGuard enter() {
        if (!RenderSystem.isOnRenderThread()) return null;
        var thread = Thread.currentThread();
        var g = STATE;
        if (owner != null && owner != thread) return null;
        g.reset();
        if (++g.depth == 1) owner = thread;
        return g;
    }

    private void reset() { region = active = regular = shadow = null; }

    public static void barrier() {
        var thread = owner;
        if (thread == null || thread != Thread.currentThread()) return;
        STATE.reset();
    }

    public void leave() {
        if (owner != Thread.currentThread()) return;
        reset();
        if (--depth != 0) return;
        owner = null;
    }

    // Only the three audited passes are eligible. Look them up directly instead
    // of walking each fastutil table again. Unknown keys or maps fail open.
    private static boolean clean(Map<?,?> map) {
        if (map == null) return true;
        if (map.getClass() != Reference2ReferenceOpenHashMap.class) return false;
        int n = map.size();
        if (n == 0) return true;
        if (n > 3) return false;
        return onlyEmptyPasses(map, n);
    }

    private static boolean onlyEmptyPasses(Map<?,?> map, int n) {
        var passes = DefaultTerrainRenderPasses.ALL;
        if (passes.length != 3 || passes[0] == passes[1] || passes[0] == passes[2] || passes[1] == passes[2]) return false;
        for (var pass : passes) {
            var value = map.get(pass);
            if (value == null) continue;
            if (!(value instanceof MultiDrawBatch batch) || batch.size != 0 || batch.isFilled ||
                    batch.getMaxElementCount() != 0) return false;
            --n;
        }
        return n == 0;
    }

    public static boolean skip(Object region, Map<?,?> active, Map<?,?> regular, Map<?,?> shadow, boolean view) {
        var thread = owner;
        if (thread == null || thread != Thread.currentThread()) return false;
        var g = STATE;
        if (g.depth != 1) return false;
        if (region != null && g.region == region && g.active == active && g.regular == regular
                && g.shadow == shadow && g.shadowView == view
                && clean(active) && clean(regular) && clean(shadow)) return true;
        g.region = region;
        g.active = active;
        g.regular = regular;
        g.shadow = shadow;
        g.shadowView = view;
        return false;
    }
}
