package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 26.2 warm-up: the flight classes only, at the first resource load. Classes are resolved, not initialized. */
public final class ResourcePreload {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final long BUDGET = 80_000_000L;
    private static boolean firstLoad = true;
    private ResourcePreload() {}

    public static void afterLoad(Minecraft mc) {
        if (!RenderSystem.isOnRenderThread()) return;
        var plan = PerformanceOptions.ACTIVE;
        boolean initial = firstLoad;
        firstLoad = false;
        // The names of the newer versions' list that exist in this version.
        if (initial && plan.flightClasses()) resolve("Flight", List.of(
                "net.minecraft.client.particle.FireworkParticles",
                "io.github.hiveko.vanillafinest.fixes.elytratrails.UnfoldingWings",
                "dbrighthd.elytratrails.rendering.WingTipSampler$EmfInfo",
                "dbrighthd.elytratrails.rendering.Trail$Point",
                "com.google.common.base.CaseFormat$1",
                "net.minecraft.util.HashOps$MapHashBuilder",
                "net.minecraft.core.component.DataComponentPatch$SplitResult",
                "com.google.common.primitives.Shorts"));
    }

    // Same non-initializing lookup as FlightWarmUp. Never preload generated lambda names.
    private static void resolve(String group, List<String> names) {
        long start = System.nanoTime();
        int count = 0;
        for (String name : names) {
            if (System.nanoTime() - start >= BUDGET) break;
            try {
                if (name.contains(".elytratrails.") && !ModuleCheck.matches("elytratrails.model")) continue;
                Class.forName(name, false, ResourcePreload.class.getClassLoader());
                count++;
            } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
                LOG.debug("Skipping {} class {}", group, name, e);
            }
        }
        LOG.info("{} preload resolved {}/{} classes in {} us", group, count, names.size(),
                (System.nanoTime() - start) / 1000);
    }
}
