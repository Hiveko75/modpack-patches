package io.github.hiveko.vanillafinest.fixes;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.hiveko.vanillafinest.fixes.gui.ButtonFocus;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Minecraft 26.1.2, 26.2 and 26.3 (unobfuscated). */
public final class Platform {
    private Platform() {}

    /** Shader particles module: lets Atmosphere Tweaks ask its lists (26.x only). */
    static void linkShaderParticles() {
        io.github.hiveko.vanillafinest.fixes.shaders.ShaderParticles.linkAtmosphereTweaks();
    }

    /** Unbound key in the category "key.category.<namespace>.<path>". */
    public static KeyMapping registerKey(String name, String namespace, String path) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.UNKNOWN.getValue(),
                new KeyMapping.Category(Identifier.fromNamespaceAndPath(namespace, path))));
    }

    public static void showOverlay(Minecraft client, Component message) {
        client.player.sendOverlayMessage(message);
    }

    /** Partial tick of the frame being rendered (for interpolated view directions). */
    public static float partialTick(Minecraft client) {
        return client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    /** Button focus module: screen mouse events (Fabric API; the listener's result is "consumed", left as it was). */
    public static void registerScreenMouseHooks() {
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            ScreenMouseEvents.afterMouseClick(screen).register((s, event, consumed) -> {
                ButtonFocus.afterClick(s);
                return false;
            });
            ScreenMouseEvents.afterMouseRelease(screen).register((s, event, consumed) -> {
                ButtonFocus.afterRelease(s);
                return false;
            });
        });
    }

    static boolean hasOverlay(Minecraft client) {
        return FlightOverlay.visible(client);
    }

    static Object vanillaTexture(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }
}
