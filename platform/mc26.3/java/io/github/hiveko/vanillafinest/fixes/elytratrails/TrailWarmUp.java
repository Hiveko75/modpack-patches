package io.github.hiveko.vanillafinest.fixes.elytratrails;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.rendering.TrailPipelines;
import dbrighthd.elytratrails.util.ShaderChecksUtil;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Vector4fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 26.3 only. Resolve the same keys as a real draw. Minecraft and CBBG own all cached objects.
 *
 * <p>Contrails registers its trail pipelines with the game, so the game compiles the regular trail itself while
 * resources load; asking for it here is a cache hit and gives CBBG's lookup its starting point. What is still
 * compiled at first use is CBBG's float copy of each pipeline, and that is the part this class brings forward.
 */
public final class TrailWarmUp {
    public static final String KEY = "elytratrails.pipeline_warm_up";
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final String CBBG_VERSION = "1.5.0+mc26.3-fabric";
    private static final long BUDGET_NS = 180_000_000L;
    /** The main target was RGBA16F at an earlier resource load of this session. */
    private static boolean floatTargetSeen;

    private TrailWarmUp() {}

    public static void prepare(Minecraft mc) {
        try {
            if (!RenderSystem.isOnRenderThread()) return;
            String mode = FixesSettings.get(KEY, "true").trim();
            boolean trailOnly = "trail".equalsIgnoreCase(mode);
            // "all" is a value of the same key on 26.4; there is nothing more to prepare for it here.
            if (!trailOnly && !"true".equalsIgnoreCase(mode) && !"all".equalsIgnoreCase(mode)) return;

            if (!usesTranslucentTrails(ElytraTrailsClient.getConfig())) return;
            if (ShaderChecksUtil.isUsingShaders() || shaderPackLoaded()) {
                LOG.info("Contrails pipeline warm-up skipped for shaders");
                return;
            }

            long start = System.nanoTime();
            var trail = RenderSystem.getCompiledPipelineNullable(TrailPipelines.PIPELINE_ENTITY_TRANSLUCENT_CULL);
            if (trail == null) {
                LOG.warn("Contrails pipeline unavailable at resource load, skipping warm-up");
                return;
            }
            LOG.info("Contrails regular pipeline resolved at resource load in {} us", elapsedUs(start));
            if (!trailOnly && supportedCbbg()) prepareFloatVariants(mc, trail, start);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            LOG.warn("Skipping remaining Contrails pipeline preparation. Normal rendering stays active.", failure);
        }
    }

    static boolean usesTranslucentTrails(ModConfig config) {
        if (config == null || !config.enableAllTrails) return false;
        var local = config.clientPlayerConfig;
        if (local == null || !local.enableTrail || !local.translucentTrails
                || local.wireframeTrails || local.glowingTrails) return false;
        return true;
    }

    // Iris' API reports no pack in use before a world exists. Its "shaders enabled" setting does not help either: it is
    // on by default, also with no pack chosen. The pack itself is loaded when the renderer starts, before any resources,
    // and is null while shaders are off, no pack is chosen or the pack failed to load (read in Iris 1.11.7).
    static boolean shaderPackLoaded() throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return false;
        Object pack = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack").invoke(null);
        return !(pack instanceof Optional<?> loaded) || loaded.isPresent();
    }

    static boolean supportedCbbg() {
        return FabricLoader.getInstance().getModContainer("cbbg")
                .map(mod -> CBBG_VERSION.equals(mod.getMetadata().getVersion().getFriendlyString()))
                .orElse(false);
    }

    private static void prepareFloatVariants(Minecraft mc, CompiledRenderPipeline trail, long start)
            throws ReflectiveOperationException {
        Class<?> client = Class.forName("com.qb20nh.cbbg.CbbgClient");
        // Not isEnabled(): between two frames Presentation Tweaks answers "no" there while its 8-bit FXAA picture is
        // shown, and a reload inside a world ends between two frames. The mode is CBBG's own setting ("disabled" also
        // stands for active shaders); only its value names are readable in the released file.
        if (!(client.getMethod("getEffectiveMode").invoke(null) instanceof Enum<?> cbbgMode)
                || "DISABLED".equals(cbbgMode.name())) {
            LOG.info("Contrails float warm-up not needed, CBBG is off");
            return;
        }

        var target = mc.gameRenderer.mainRenderTarget();
        var view = target == null ? null : target.getColorTextureView();
        if (view != null && view.texture().getFormat() == GpuFormat.RGBA16_FLOAT) {
            floatTargetSeen = true;
            resolveFloatVariants(trail, view, start);
        } else if (floatTargetSeen) {
            // An FXAA picture stands in for the main one (see above); the next frame is drawn in RGBA16F again. The
            // lookup only reads the format, so a texture of one pixel takes the place of the real target.
            var device = RenderSystem.getDevice();
            try (GpuTexture texture = device.createTexture("Modpack Patches float format",
                    GpuTexture.USAGE_RENDER_ATTACHMENT, GpuFormat.RGBA16_FLOAT, 1, 1, 1, 1);
                    GpuTextureView standIn = device.createTextureView(texture)) {
                resolveFloatVariants(trail, standIn, start);
            }
        } else {
            LOG.info("Contrails float warm-up skipped, no RGBA16F main target at resource load");
        }
    }

    private static void resolveFloatVariants(CompiledRenderPipeline trail, GpuTextureView view, long start)
            throws ReflectiveOperationException {
        // Stock CBBG 1.5.0 for 26.3. Its float lookup caches by original and attachment format.
        Method lookup = Class.forName("com.qb20nh.cbbg.render.e")
                .getMethod("a", CompiledRenderPipeline.class, List.class);
        var attachments = List.of(new RenderPassDescriptor.Attachment<Optional<Vector4fc>>(view, Optional.empty()));
        List<RenderPipeline> keys = candidates();
        int ready = 0;
        int attempted = 0;
        for (RenderPipeline key : keys) {
            // A driver call cannot be interrupted. Only start another lookup within the soft budget.
            if (System.nanoTime() - start >= BUDGET_NS) break;
            attempted++;
            boolean first = key == TrailPipelines.PIPELINE_ENTITY_TRANSLUCENT_CULL;
            var original = first ? trail : RenderSystem.getCompiledPipelineNullable(key);
            if (original == null) continue;
            Object variant = lookup.invoke(null, original, attachments);
            if (variant instanceof CompiledRenderPipeline && variant != original) {
                ready++;
            } else if (first) {
                LOG.warn("CBBG returned no distinct float trail pipeline, stopping warm-up");
                break;
            }
        }
        LOG.info("Contrails resource load resolved {}/{} float variants ({} attempted, {} us including regular trail)",
                ready, keys.size(), attempted, elapsedUs(start));
    }

    private static long elapsedUs(long start) {
        return (System.nanoTime() - start) / 1_000L;
    }

    // The trail plus the sixteen vanilla variants reused in both 26.3 v8 captures.
    static List<RenderPipeline> candidates() {
        return List.of(TrailPipelines.PIPELINE_ENTITY_TRANSLUCENT_CULL,
                RenderPipelines.ARMOR_CUTOUT_NO_CULL, RenderPipelines.ARMOR_CUTOUT_NO_CULL_GLINT,
                RenderPipelines.ITEM_CUTOUT, RenderPipelines.ITEM_CUTOUT_GLINT,
                RenderPipelines.ENTITY_SOLID, RenderPipelines.ENTITY_CUTOUT_Z_OFFSET,
                RenderPipelines.ENTITY_SOLID_Z_OFFSET_FORWARD, RenderPipelines.ITEM_TRANSLUCENT,
                RenderPipelines.ENTITY_CUTOUT_CULL, RenderPipelines.GLINT, RenderPipelines.BANNER_PATTERN,
                RenderPipelines.EYES, RenderPipelines.WATER_MASK, RenderPipelines.ENTITY_SHADOW,
                RenderPipelines.TEXT, RenderPipelines.TEXT_POLYGON_OFFSET);
    }
}
