package io.github.hiveko.vanillafinest.fixes.gui;

import io.github.hiveko.vanillafinest.fixes.PatchOwners;
import io.github.hiveko.vanillafinest.fixes.Platform;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * Button focus (legacy fallback, every version): since 1.19.4 a button or slider clicked with the mouse keeps the
 * keyboard focus, so it stays drawn highlighted until something else takes the focus (MC-259387). After a
 * mouse click on a button, and after the mouse is released from a slider, the screen's focus is cleared, so
 * the widget looks normal again. Keyboard navigation (Tab, arrow keys) is not touched. This module
 * uses Fabric API's screen events.
 */
public final class ButtonFocus {
    private ButtonFocus() {}

    /** Starts the module; fallback for packs without the Presentation Tweaks implementation. */
    public static boolean init() {
        FabricLoader loader = FabricLoader.getInstance();
        if (PatchOwners.presentation("gui/ButtonFocus")
                || loader.isModLoaded("buttonfix") || !loader.isModLoaded("fabric-api")) {
            return false;
        }
        Platform.registerScreenMouseHooks();
        return true;
    }

    /** After a mouse click in a screen. */
    public static void afterClick(Screen screen) {
        if (focused(screen) instanceof AbstractButton) {
            screen.clearFocus();
        }
    }

    /** After the mouse button is released in a screen (a slider keeps the focus while it is dragged). */
    public static void afterRelease(Screen screen) {
        if (focused(screen) instanceof AbstractSliderButton) {
            screen.clearFocus();
        }
    }

    /** The innermost focused widget of the screen, or null. */
    private static GuiEventListener focused(Screen screen) {
        ComponentPath path = screen.getCurrentFocusPath();
        while (path instanceof ComponentPath.Path inner) {
            path = inner.childPath();
        }
        return path == null ? null : path.component();
    }
}
