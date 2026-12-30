package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 1.21.11 client config only: those performance patches of the newer game versions that have the same code to hook
 * here, bound to the 1.21.11 pack's own mod versions and class files. Delegate the existing Modpack Patches modules
 * unchanged. The others have nothing to attach to in this version's mods, or would be new code.
 */
public final class PerformancePlugin extends PerformanceSelection {
    private static final String SODIUM = "0.8.12+mc1.21.11";
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    public PerformancePlugin() {
        super("1.21.11");
    }

    @Override protected void select(FabricLoader loader) {
        boolean sodium = flag("sodium", true)
                && matches("sodium", SODIUM,
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer.class",
                    "81D3D7FF938AE1ED8B9D2C16CDE6830ED0E5AD08C80C68124BCF79982C0DD451",
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer$BufferReference.class",
                    "A85C3D80C007FEBBEDB21F7BB8545ABFEFB77B1B58D3451E72280D2B5895FF87");
        boolean readiness = flag("readiness", true)
                && matches("sodium", SODIUM,
                    CHUNK + "map/ChunkTracker.class",
                    "056582B5BDC629C5D03FCD79F9DC42CA6435F27FDA7C2448A62C596EE7206800",
                    CHUNK + "map/ChunkStatus.class",
                    "8B887035B80BFA4D046B24630A6CD6805255E5D591D35E66AF10F89EBA6122C7");
        // No checksum of the game's render state class here: this version runs with renamed game classes.
        boolean touch = flag("touch", true)
                && matches("touch_n_motion", "1.0.5",
                    "strm/touchnmotion/interaction/DrawnEntities.class",
                    "69CCD47E99C67356625F543D062C09CF43F8D6CFABCF37B11C2921B8147B8F50",
                    "strm/touchnmotion/mixin/modern/StateEntityMixin.class",
                    "1B6F7C16EBEF753EB0F6FEF8B3B0B25BA58B8AC3AE0A10D274EF30F42ECEB859");

        // A switch of its own under the Sodium one, so this change can be compared alone: off, everything else stays.
        add(sodium && flag("nativeBuffer", true), "NativeBufferMixin");
        add(readiness, "ChunkTrackerMixin");
        add(touch, "LivingStateMixin", "DrawnEntitiesMixin");
        logSelection();
    }
}
