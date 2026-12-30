package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.MixinPlugin;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Shared selection lifecycle. Each target supplies only its own verified patches and layout hooks. */
public abstract class PerformanceSelection extends MixinPlugin {
    protected static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final String PREFIX = "io.github.hiveko.vanillafinest.fixes.mixin.performance.";
    private final Set<String> selected = new LinkedHashSet<>();
    private final String version;

    protected PerformanceSelection(String version) {
        this.version = version;
    }

    @Override public final void onLoad(String mixinPackage) {
        super.onLoad(mixinPackage);
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("vf_frame_trials")) {
            LOG.info("Performance patches disabled while Frame Trials is installed.");
            return;
        }
        var game = loader.getModContainer("minecraft").orElse(null);
        if (game == null || !version.equals(game.getMetadata().getVersion().getFriendlyString())) return;
        if (!Boolean.parseBoolean(FixesSettings.get("performance.enabled", "true").trim())) return;
        select(loader);
    }

    protected abstract void select(FabricLoader loader);

    protected final void logSelection() {
        LOG.info("{} performance mixins selected {}", version, selected);
    }

    protected boolean applyLayout(String name, ClassNode node) {
        return !"ChunkTrackerMixin".equals(name) || LoopGuards.readiness(node);
    }

    protected final void add(boolean enabled, String... names) {
        if (enabled) java.util.Collections.addAll(selected, names);
    }

    @Override public final boolean shouldApplyMixin(String target, String mixin) {
        if (!mixin.startsWith(PREFIX)) return super.shouldApplyMixin(target, mixin);
        return selected.contains(mixin.substring(PREFIX.length()));
    }

    @Override public final void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (!mixin.startsWith(PREFIX)) {
            super.postApply(target, node, mixin, info);
            return;
        }
        String name = mixin.substring(PREFIX.length());
        boolean applied = applyLayout(name, node);
        if (applied) LOG.info("Applied performance patch {} to {}", name, target);
        else LOG.warn("Unexpected layout in {}. Skipped performance patch {}", target, name);
    }
}
