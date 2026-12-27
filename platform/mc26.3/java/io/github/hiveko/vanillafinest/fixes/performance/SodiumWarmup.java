package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import java.util.List;
import java.util.Optional;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.oit.OitStage;

/**
 * Loaded only after the 0.9.3-beta.1 bytecode check.
 *
 * <p>Sodium 0.9.3 has no pipeline factory outside its chunk renderer: {@code ShaderChunkRenderer.compileProgram}
 * builds a pass's pipeline on first use and keeps it in the static {@code programs} map, which every renderer shares.
 * So the pipelines are asked from that same method, through a renderer that is never drawn with. Its constructor only
 * stores the vertex type and format (unlike DefaultChunkRenderer's, which makes a draw context), so nothing is created
 * on the graphics card and there is nothing to delete. A world's renderer then finds the same objects in the map.
 * Presentation Tweaks' Sky Fade is part of these pipelines on 26.3 (it rewrites the shader source), so there are no
 * separate Sky Fade variants to prepare.
 */
final class SodiumWarmup {
    private SodiumWarmup() {}

    private static final class Programs extends ShaderChunkRenderer {
        Programs(ChunkVertexType type) {
            super(type);
        }

        RenderPipeline of(TerrainRenderPass pass) {
            // A null stage is what begin() passes while Improved Transparency is off.
            return compileProgram(pass, null);
        }

        @Override public void prepare(ChunkRenderListIterable lists, CameraTransform camera, boolean translucent) {}

        @Override public void render(ChunkRenderMatrices matrices, ChunkRenderListIterable lists, TerrainRenderPass pass,
                CameraTransform camera, FogParameters fog, boolean indexed, RenderPass renderPass, GpuSampler sampler,
                GpuBufferSlice slice, GpuBuffer buffer, OitStage stage) {}

        @Override public void rotate() {}
    }

    static void run(Minecraft mc, List<RenderPassDescriptor.Attachment<Optional<org.joml.Vector4fc>>> floats) {
        var programs = new Programs(ChunkMeshFormats.getCurrent());
        for (var pass : List.of(DefaultTerrainRenderPasses.SOLID, DefaultTerrainRenderPasses.CUTOUT,
                DefaultTerrainRenderPasses.TRANSLUCENT)) {
            ResourcePreload.warm("terrain", programs.of(pass), floats);
        }
    }
}
