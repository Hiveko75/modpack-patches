package io.github.hiveko.vanillafinest.fixes.clouds;

import io.github.hiveko.vanillafinest.fixes.Platform;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Toggles Better Clouds' "Enable" option with a key binding (from Better Clouds Toggle).
 *
 * Better Clouds is not compiled against or bundled: its config is reached by name at run time
 * (ConfigManager.instance().enabled, saved with ConfigManager.handler().save()), exactly the
 * field its own settings screen changes. Better Clouds checks the field every frame, so the
 * switch takes effect immediately; vanilla clouds are drawn while it is off.
 */
public final class CloudsToggle {
    /** Kept from Better Clouds Toggle, so existing key bindings and translations still apply. */
    public static final String MOD_ID = "better-clouds-toggle";
    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");

    private record Handles(Method isInitialized, Method instance, Method handler, Method save, Field enabled) {}
    private Handles handles;

    private CloudsToggle() {}

    public static void init() {
        KeyMapping toggleKey = Platform.registerKey("key." + MOD_ID + ".toggle", MOD_ID, "keys");
        var clouds = new CloudsToggle();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Own the key queue, reflection cache and Mellow selection together on the client thread.
            if (!client.isSameThread()) return;
            while (toggleKey.consumeClick()) {
                clouds.toggle(client);
            }
            MellowPreset.tick();
            VoxyCloudDepth.tick();
        });
    }

    private void toggle(Minecraft client) {
        Component message;
        try {
            if (handles == null) handles = resolve();
            if (!(boolean) handles.isInitialized.invoke(null)) return;
            Object config = handles.instance.invoke(null);
            boolean now = !handles.enabled.getBoolean(config);
            handles.enabled.setBoolean(config, now);
            handles.save.invoke(handles.handler.invoke(null));
            Component state = Component.translatable(MOD_ID + ".message." + (now ? "on" : "off"))
                    .withStyle(now ? ChatFormatting.GREEN : ChatFormatting.RED);
            message = Component.translatable(MOD_ID + ".message", state).withStyle(ChatFormatting.GRAY);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.error("Could not toggle Better Clouds", e);
            message = Component.translatable(MOD_ID + ".message.failed").withStyle(ChatFormatting.RED);
        }
        if (client.player != null) {
            Platform.showOverlay(client, message);
        }
    }

    private static Handles resolve() throws ReflectiveOperationException {
        ClassLoader loader = CloudsToggle.class.getClassLoader();
        Class<?> manager = Class.forName("com.qendolin.betterclouds.config.ConfigManager", true, loader);
        Class<?> config = Class.forName("com.qendolin.betterclouds.config.Config", true, loader);
        Class<?> handlerType = Class.forName("dev.isxander.yacl3.config.v2.api.ConfigClassHandler", true, loader);
        return new Handles(manager.getMethod("isInitialized"), manager.getMethod("instance"),
                manager.getMethod("handler"), handlerType.getMethod("save"), config.getField("enabled"));
    }
}
