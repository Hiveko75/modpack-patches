package io.github.hiveko.vanillafinest.fixes.iris;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class WaterSkyTest {
    private final CommandEncoder encoder = mock(CommandEncoder.class);
    private final GpuTexture texture = mock(GpuTexture.class);
    private final CameraRenderState camera = new CameraRenderState();
    private final LevelTargetBundle targets = new LevelTargetBundle();

    @SuppressWarnings("unchecked")
    private void clear(FogType fog) {
        var device = mock(GpuDevice.class);
        var target = mock(RenderTarget.class);
        when(device.createCommandEncoder()).thenReturn(encoder);
        when(target.getColorTexture()).thenReturn(texture);
        targets.sky = mock(ResourceHandle.class);
        when(targets.sky.get()).thenReturn(target);
        camera.fogType = fog;
        camera.fogData = new FogData();
        camera.fogData.color = new Vector4f(0.1F, 0.2F, 0.6F, 1.0F);
        try (var render = mockStatic(RenderSystem.class)) {
            render.when(RenderSystem::getDevice).thenReturn(device);
            WaterSky.clear(camera, targets);
        }
    }

    @Test
    void waterFillsTheSkyWithTheFogColour() {
        clear(FogType.WATER);
        verify(encoder).clearColorTexture(texture, camera.fogData.color);
        verifyNoMoreInteractions(encoder);
    }

    @Test
    void openAirLeavesTheSkyAlone() {
        clear(FogType.NONE);
        verifyNoInteractions(encoder, targets.sky);
    }
}
