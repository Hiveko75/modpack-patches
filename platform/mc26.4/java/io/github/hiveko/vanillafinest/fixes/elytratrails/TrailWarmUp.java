package io.github.hiveko.vanillafinest.fixes.elytratrails;

import java.util.ArrayList;
import java.util.List;

import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.config.ClientConfig;
import dbrighthd.elytratrails.rendering.TrailPipelines;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Contrails 1.6.11 builds its render types with RenderPipelines.entity, but keeps its four variants
 * outside EntityRenderPipelineVariant.values(). Add them only at the game's reload call site so
 * CBBG can see the same keys and prepare float copies too. Never retain a pipeline across reloads.
 */
public final class TrailWarmUp {
    public static final String KEY = "elytratrails.pipeline_warm_up";
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");

    private TrailWarmUp() {}

    public static List<EntityRenderPipelineVariant> include(List<EntityRenderPipelineVariant> original) {
        try {
            String mode = FixesSettings.get(KEY, "true").trim();
            if ("false".equalsIgnoreCase(mode)) return original;
            var config = ElytraTrailsClient.getConfig();
            if (config == null || !config.enableAllTrails) return original;

            var variants = new ArrayList<>(original);
            if ("all".equalsIgnoreCase(mode)) {
                // Pack overrides and server-supplied trail styles may differ from both local profiles.
                add(variants, TrailPipelines.TRANSLUCENT);
                add(variants, TrailPipelines.TRANSLUCENT_EMISSIVE_UNLIT);
                add(variants, TrailPipelines.CUTOUT);
                add(variants, TrailPipelines.CUTOUT_EMISSIVE_UNLIT);
            } else {
                addProfile(variants, config.clientPlayerConfig);
                if (!config.useSameDefaultsForOthers) addProfile(variants, config.otherPlayerConfig);
            }
            int added = variants.size() - original.size();
            if (added == 0) return original;
            LOGGER.info("Elytra Contrails added {} trail variant(s) to the pipeline preload list", added);
            return variants;
        } catch (RuntimeException | LinkageError failure) {
            LOGGER.warn("Could not select Elytra Contrails pipelines, leaving the preload list unchanged", failure);
            return original;
        }
    }

    private static void addProfile(List<EntityRenderPipelineVariant> variants, ClientConfig profile) {
        if (profile == null || !profile.enableTrail) return;
        if (profile.translucentTrails) {
            add(variants, profile.glowingTrails ? TrailPipelines.TRANSLUCENT_EMISSIVE_UNLIT : TrailPipelines.TRANSLUCENT);
        } else {
            add(variants, profile.glowingTrails ? TrailPipelines.CUTOUT_EMISSIVE_UNLIT : TrailPipelines.CUTOUT);
        }
    }

    private static void add(List<EntityRenderPipelineVariant> variants, EntityRenderPipelineVariant variant) {
        if (!variants.contains(variant)) variants.add(variant);
    }
}
