package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;

public final class PerformancePlugin extends ArenaSelection {
    @Override void selectExtra(FabricLoader loader) {
        add(supportsVoxy(loader), "VoxelIngestMixin");
    }

    @Override protected boolean applyLayout(String name, ClassNode node) {
        return "VoxelIngestMixin".equals(name) ? VoxyLoopGuard.voxy(node) : super.applyLayout(name, node);
    }

    private static boolean supportsVoxy(FabricLoader loader) {
        return flag("voxy", true) && loader.isModLoaded("voxy") && !PerformanceOptions.legacyExtra()
                && matches("voxy", "0.2.20-beta",
                    "me/cortex/voxy/common/world/service/VoxelIngestService.class",
                    "2DF55927019DBE440D4605E7D2AA9C6C4AEC1F3ACA167EC61AD936735BB3F0E5")
                && matches("minecraft", "26.3",
                    "net/minecraft/world/level/lighting/LevelLightEngine.class",
                    "4C3D60552B9A224207DE0E873151B9F092B6BED1E37B32D343FC04F638754AA9");
    }
}
