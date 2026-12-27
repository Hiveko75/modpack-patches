package io.github.hiveko.vanillafinest.fixes;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.hiveko.vanillafinest.fixes.gui.ButtonFocus;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Minecraft 1.21.11 (obfuscated, built with Mojang mappings and remapped). */
public final class Platform {
    private Platform() {}

    /** Shader particles module: lets Atmosphere Tweaks ask its lists (26.x only). */
    static void linkShaderParticles() {
        // no shader particles module in this version
    }

    /** Unbound key in the category "key.category.<namespace>.<path>". */
    public static KeyMapping registerKey(String name, String namespace, String path) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.UNKNOWN.getValue(),
                new KeyMapping.Category(Identifier.fromNamespaceAndPath(namespace, path))));
    }

    public static void showOverlay(Minecraft client, Component message) {
        client.player.displayClientMessage(message, true);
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
        return client.getOverlay() != null;
    }

    static Object vanillaTexture(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }
}
