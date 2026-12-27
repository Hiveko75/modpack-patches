package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.textures.GpuSampler;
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

/**
 * Loaded only after the Sodium 0.9.1 bytecode check. A pilot: {@code performance.terrainPipelines} is off by default.
 *
 * <p>Sodium 0.9.1 builds a terrain pass's pipeline in {@code ShaderChunkRenderer.compileProgram} on first use and
 * keeps it in the static {@code programs} map, which every renderer shares; {@code begin} looks up that same map. So
 * the pipelines are asked from that same method, through a renderer that is never drawn with. Its constructor only
 * stores the vertex type and format (unlike DefaultChunkRenderer's, which makes a draw context), so nothing is created
 * on the graphics card and there is nothing to delete. A world's renderer then finds the same objects in the map.
 * Presentation Tweaks' Sky Fade is part of these pipelines on 26.2 (it rewrites the shader source and widens the bind
 * group when the class loads), so there are no separate Sky Fade variants to prepare.
 */
final class SodiumWarmup {
    private SodiumWarmup() {}

    private static final class Programs extends ShaderChunkRenderer {
        Programs(ChunkVertexType type) {
            super(type);
        }

        RenderPipeline of(TerrainRenderPass pass) {
            return compileProgram(pass);
        }

        @Override public void render(ChunkRenderMatrices matrices, ChunkRenderListIterable lists, TerrainRenderPass pass,
                CameraTransform camera, FogParameters fog, boolean indexed, GpuSampler sampler, GpuBufferSlice slice,
                GpuBuffer buffer) {}

        @Override public void rotate() {}
    }

    /** {@code floats}: the main target's colour attachment when CBBG swaps pipelines for it (Vulkan), else null. */
    static void run(List<RenderPassDescriptor.Attachment<Optional<org.joml.Vector4fc>>> floats) {
        var programs = new Programs(ChunkMeshFormats.getCurrent());
        for (var pass : List.of(DefaultTerrainRenderPasses.SOLID, DefaultTerrainRenderPasses.CUTOUT,
                DefaultTerrainRenderPasses.TRANSLUCENT)) {
            ResourcePreload.warm("terrain", programs.of(pass), floats);
        }
    }
}
