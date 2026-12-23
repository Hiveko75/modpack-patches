package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import org.slf4j.LoggerFactory;

/** Off during timing runs. Counts only the private trail queries, never the main player renderer. */
public final class Counts {
    private Counts() {}
    public static final boolean ON = Boolean.getBoolean("vf.players.stats");
    public static long grounded, hits, misses, snaps, shared, fallback, emptyTrees, searches;
    public static long wingHit, wingMiss, wingDraws, bodyDraws, pointPasses, snapPasses;
    private static long last;

    public static void pass(boolean point) {
        if (point) pointPasses++; else snapPasses++;
        long now = System.nanoTime();
        if (last == 0) last = now;
        if (now - last < 10_000_000_000L) return;
        LoggerFactory.getLogger("Vanilla Finest Fixes").info(
                "Contrails players, {} ms, point passes {} snap passes {} wing draws {} body draws {} grounded {} "
                + "settings hits {} misses {} skipped speed {} shared states {} fallback {} empty trees {} live searches {} wing reuse {} wing fallback {}",
                (now - last) / 1_000_000L, pointPasses, snapPasses, wingDraws, bodyDraws, grounded, hits, misses,
                snaps, shared, fallback, emptyTrees, searches, wingHit, wingMiss);
        grounded = hits = misses = snaps = shared = fallback = emptyTrees = searches = 0;
        wingHit = wingMiss = wingDraws = bodyDraws = pointPasses = snapPasses = 0;
        last = now;
    }
}
