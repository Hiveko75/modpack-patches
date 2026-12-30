package io.github.hiveko.vanillafinest.fixes.performance;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** One single-writer journal per client lighting layer. Never referenced by readers. */
public final class LightPages<V> {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private final Thread owner = Thread.currentThread();
    private final String layer;
    private final boolean verify;
    private final LongOpenHashSet dirty = new LongOpenHashSet();
    private LightSnapshot<V> previous;
    private volatile boolean disabled;
    private boolean armed;
    private long copies;

    public LightPages(String layer, boolean verify) {
        this.layer = layer;
        this.verify = verify;
    }

    private boolean available() {
        if (disabled) {
            releaseOnOwner();
            return false;
        }
        if (Thread.currentThread() == owner) return true;
        disable("unexpected writer thread");
        return false;
    }

    private void disable(String why) {
        disabled = true;
        releaseOnOwner();
        LOG.warn("Light pages {} disabled for this storage ({}). Using vanilla copies.", layer, why);
    }

    // A foreign writer can disable the journal, but only its owner can discard the state.
    private void releaseOnOwner() {
        if (Thread.currentThread() != owner) return;
        armed = false;
        previous = null;
        dirty.clear();
    }

    public void changed(long key) {
        if (available() && previous != null) dirty.add(key);
    }

    public void prepare() {
        if (!available()) return;
        if (armed) disable("interrupted copy");
        else armed = true;
    }

    public void finish() {
        if (disabled) releaseOnOwner();
        else if (armed) disable("copy hook missing");
    }

    /** Only the clone reached from the armed swap is eligible. The sky column clone stays vanilla. */
    public Long2ObjectOpenHashMap<V> snapshot(Long2ObjectOpenHashMap<V> source) {
        if (!available() || !armed) return source.clone();
        armed = false;
        if (source.getClass() != Long2ObjectOpenHashMap.class || source.defaultReturnValue() != null) {
            disable("unsupported source map");
            return source.clone();
        }

        Long2ObjectOpenHashMap<V> vanilla = verify ? source.clone() : null;
        try {
            LightSnapshot<V> next = previous == null ? LightSnapshot.seed(source)
                    : previous.update(source, dirty);
            if (snapshotMismatch(next, source, vanilla)) {
                disable("snapshot mismatch");
            } else if (!disabled) {
                publishSnapshot(next);
                return verify ? vanilla : next;
            }
        } catch (RuntimeException failure) {
            disable(failure.toString());
        }
        return verify ? vanilla : source.clone();
    }

    private boolean snapshotMismatch(LightSnapshot<V> next, Long2ObjectOpenHashMap<V> source,
                                     Long2ObjectOpenHashMap<V> vanilla) {
        return next.size() != source.size() || (verify && !next.identical(vanilla));
    }

    private void publishSnapshot(LightSnapshot<V> next) {
        previous = next;
        dirty.clear();
        copies++;
        if (copies == 1 || (verify && copies % 1000 == 0)) {
            LOG.info("Light pages {} mode={} snapshots={} sections={}", layer,
                    verify ? "verify" : "active", copies, next.size());
        }
    }
}
