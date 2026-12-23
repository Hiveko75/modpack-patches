package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.rendering.EntityTrailGroup;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import java.util.Map;

/** A player can gain or lose an emitter before the next recorded trail point. */
public final class SnapCounts {
    private SnapCounts() {}

    public static void check(boolean recording, boolean snap, Map<Integer, List<Emitter>> gathered,
                             Int2ObjectMap<EntityTrailGroup> active) {
        if (recording || !snap || gathered.isEmpty() || active.isEmpty()) return;
        // The player pass clears this map first. Other entities are sampled later.
        var entries = gathered.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            var group = active.get(entry.getKey().intValue());
            if (group != null && group.trails().size() != entry.getValue().size()) {
                // A missing snap list makes the renderer use the last recorded positions.
                // Keep the group intact. Contrails reconciles its size on the next sample.
                entries.remove();
            }
        }
    }
}
