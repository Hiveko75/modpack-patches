package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 1.21.1 client config only: those performance patches of the newer game versions that have the same code to hook
 * here, bound to the 1.21.1 pack's own mod versions and class files. Delegate the existing Modpack Patches modules
 * unchanged. The others have nothing to attach to in this version's mods, or would be new code.
 */
public final class PerformancePlugin extends PerformanceSelection {
    private static final String SODIUM = "0.8.13+mc1.21.1";
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    public PerformancePlugin() {
        super("1.21.1");
    }

    @Override protected void select(FabricLoader loader) {
        boolean sodium = flag("sodium", true)
                && matches("sodium", SODIUM,
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer.class",
                    "66FCBE6B0AC654216BC642F0E9590A2474C075E70DED7CC9CB1AE5E3FDCB3AA1",
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer$BufferReference.class",
                    "5D1010F83EBD1B80DC89A7436764E100361BB1E32BC44CEEB9943525A581A718");
        boolean readiness = flag("readiness", true)
                && matches("sodium", SODIUM,
                    CHUNK + "map/ChunkTracker.class",
                    "056582B5BDC629C5D03FCD79F9DC42CA6435F27FDA7C2448A62C596EE7206800",
                    CHUNK + "map/ChunkStatus.class",
                    "8B887035B80BFA4D046B24630A6CD6805255E5D591D35E66AF10F89EBA6122C7");

        // A switch of its own under the Sodium one, so this change can be compared alone: off, everything else stays.
        add(sodium && flag("nativeBuffer", true), "NativeBufferMixin");
        add(readiness, "ChunkTrackerMixin");
        logSelection();
    }
}
