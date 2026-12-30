package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.rendering.EntityTrailGroup;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.*;

public final class SnapCountTests {
    @org.junit.jupiter.api.Test
    void regression() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        int cases = 0;
        for (boolean recording : new boolean[]{true, false})
        for (boolean snap : new boolean[]{true, false})
        for (int bodyBefore = 0; bodyBefore < 2; bodyBefore++)
        for (int bodyAfter = 0; bodyAfter < 2; bodyAfter++)
        for (int oldTips : new int[]{2, 4})
        for (int newTips : new int[]{0, 1, 2, 4}) {
            int before = oldTips + bodyBefore;
            int after = newTips + bodyAfter;
            var active = new Int2ObjectOpenHashMap<EntityTrailGroup>();
            var group = new EntityTrailGroup(Collections.nCopies(before, null));
            active.put(1, group);
            active.put(2, group);
            Map<Integer,List<Emitter>> gathered = new HashMap<>();
            var stable = Collections.<Emitter>nCopies(before, null);
            gathered.put(1, Collections.nCopies(after, null));
            gathered.put(2, stable);
            gathered.put(3, stable);
            SnapCounts.check(recording, snap, gathered, active);
            boolean valid = recording || !snap || before == after;
            if (valid != gathered.containsKey(1) || gathered.get(2) != stable || gathered.get(3) != stable
                    || active.size() != 2 || active.get(1) != group || group.trails().size() != before)
                throw new AssertionError("case " + cases);
            cases++;
        }
        System.out.println("PASS " + cases + " snap count cases");
    }
}
