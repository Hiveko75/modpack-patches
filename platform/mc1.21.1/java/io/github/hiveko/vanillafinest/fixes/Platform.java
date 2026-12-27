package io.github.hiveko.vanillafinest.fixes;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.hiveko.vanillafinest.fixes.gui.ButtonFocus;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Minecraft 1.21 - 1.21.1 (obfuscated, built with Mojang mappings and remapped). */
public final class Platform {
    private Platform() {}

    /** Shader particles module: lets Atmosphere Tweaks ask its lists (26.x only). */
    static void linkShaderParticles() {
        // no shader particles module in this version
    }

    /** Unbound key; before 1.21.9 the category is its translation key, "key.category.<namespace>.<path>". */
    public static KeyMapping registerKey(String name, String namespace, String path) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.UNKNOWN.getValue(),
                "key.category." + namespace + "." + path));
    }

    public static void showOverlay(Minecraft client, Component message) {
        client.player.displayClientMessage(message, true);
    }

    /** Partial tick of the frame being rendered (for interpolated view directions). */
    public static float partialTick(Minecraft client) {
        return client.getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** Button focus module: screen mouse events (Fabric API). */
    public static void registerScreenMouseHooks() {
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            ScreenMouseEvents.afterMouseClick(screen).register((s, mouseX, mouseY, button) -> ButtonFocus.afterClick(s));
            ScreenMouseEvents.afterMouseRelease(screen).register((s, mouseX, mouseY, button) -> ButtonFocus.afterRelease(s));
        });
    }

    static boolean hasOverlay(Minecraft client) {
        return client.getOverlay() != null;
    }

    static Object vanillaTexture(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("minecraft", path);
    }
}
