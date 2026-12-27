package io.github.hiveko.vanillafinest.fixes.performance;

import java.lang.reflect.Method;
import java.util.List;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.slf4j.LoggerFactory;
import net.minecraft.client.Minecraft;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderCompilationParameters;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.SodiumTerrainPipelines;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;

// Loaded only after the 0.9.4 bytecode check. Match ShaderChunkRenderer.begin for non-OIT draws.
final class SodiumWarmup {
    private static final String PT = "io.github.hiveko.presentationtweaks.";
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("Modpack Patches");

    private static Method fadeSelector() {
        try {
            // Mirror the optional mod's own mixin and runtime checks. Only select() builds
            // and caches the variant. Never synthesize a replacement from the shader name.
            if (Class.forName(PT + "Overlaps").getMethod("installed", String.class)
                    .invoke(null, "sky_fade") != null
                    || !Boolean.TRUE.equals(Class.forName(PT + "skyfade.SodiumCheck")
                            .getMethod("matches").invoke(null))
                    || !Boolean.TRUE.equals(Class.forName(PT + "skyfade.SkyFade")
                            .getMethod("active").invoke(null))) {
                LOG.info("Presentation Tweaks Sky Fade inactive");
                return null;
            }
            return Class.forName(PT + "skyfade.TerrainFadePipeline")
                    .getMethod("select", RenderPipeline.class);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("Sky Fade selector unavailable", e);
            return null;
        }
    }

    static void run(Minecraft mc, ResourcePreload.FloatPass floats, PerformanceOptions plan) {
        Method select = plan.skyFade() && mc.options.improvedFog().get() ? fadeSelector() : null;
        if (!plan.terrain() && select == null) return;
        var format = ChunkMeshFormats.getCurrent();
        boolean spherical = SodiumClientMod.options().performance.useSphericalRenderFog;
        for (var pass : List.of(DefaultTerrainRenderPasses.SOLID, DefaultTerrainRenderPasses.CUTOUT,
                DefaultTerrainRenderPasses.TRANSLUCENT)) {
            for (boolean mask : new boolean[]{false, true}) {
                var parameters = new ShaderCompilationParameters(pass, null, mc.options.improvedFog().get(),
                        mc.gameRenderer.useImprovedTransparency(), mask, spherical, format);
                var pipeline = SodiumTerrainPipelines.compileProgram(parameters);
                if (plan.terrain())
                    ResourcePreload.warm("terrain mask=" + mask, pipeline, floats);
                if (select != null) {
                    try {
                        var selected = select.invoke(null, pipeline);
                        if (selected instanceof RenderPipeline fade && fade != pipeline)
                            ResourcePreload.warm("Sky Fade mask=" + mask, fade, floats);
                    } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                        LOG.warn("Skipping remaining Sky Fade variants for this load", e);
                        select = null;
                        if (!plan.terrain()) return;
                    }
                }
            }
        }
    }
}
