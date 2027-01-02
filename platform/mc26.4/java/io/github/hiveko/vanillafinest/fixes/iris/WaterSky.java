package io.github.hiveko.vanillafinest.fixes.iris;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.material.FogType;

/**
 * With Improved Fog on, 26.4 draws the sky into a picture of its own, and only the sky step fills that picture with
 * the fog colour. Without a shader pack, Iris 1.12.5 ends the step early while the camera is under water, before the
 * fill, so a sky from an earlier frame stays and shows behind the terrain. Iris also switches off the Sodium mixin that
 * would have prevented it ("sodium:options" in its fabric.mod.json). Fixed in Iris' source after 1.12.5
 * (IrisShaders/Iris#3565).
 */
public final class WaterSky {
    private WaterSky() {}

    /** Fills the sky picture the way the game does when there is no sky to draw. Call outside a render pass. */
    public static void clear(CameraRenderState camera, LevelTargetBundle targets) {
        if (camera.fogType == FogType.NONE) return;
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorTexture(targets.sky.get().getColorTexture(), camera.fogData.color);
    }
}
