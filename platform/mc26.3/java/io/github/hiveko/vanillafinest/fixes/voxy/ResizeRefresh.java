package io.github.hiveko.vanillafinest.fixes.voxy;

import java.lang.reflect.Method;

import com.mojang.blaze3d.platform.Window;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.VanillaFinestFixes;
import io.github.hiveko.vanillafinest.fixes.mixin.voxy.MinecraftInvoker;
import io.github.hiveko.vanillafinest.fixes.mixin.voxy.WindowInvoker;
import net.minecraft.client.Minecraft;

/**
 * Repeats, for every new Voxy renderer, what leaving and re-entering fullscreen does to the game's buffers.
 *
 * <p>Measured on 26.3 with Voxy 0.2.20, Iris 1.11.7 and Complementary Unbound + Euphoria Patches (RTX 5090,
 * 3840x2160): a newly created Voxy renderer (after joining a world, after a shader reload, after Voxy or its
 * rendering was switched off and on) needs about 2.3 ms of GPU time for its opaque pass, where the same quads
 * take about 0.6 ms after the window was resized and resized back (F11 twice). Why is not known. Telling only
 * Voxy about another size did not help (first version of this module), so this goes one level up.
 *
 * <p>Two ways, chosen with {@code voxyResizeRefresh} in config/modpack-patches.properties:
 * <ul>
 *   <li>{@code buffers} (default): the game is told that its framebuffer is one pixel row lower, through the
 *       same method the window uses when its size changes ({@code Window.onFramebufferResize}), and one tick
 *       later it is told the real size again. The game, Iris, Voxy and every other mod resize their buffers
 *       twice, as with F11; the window itself is not touched. Tested in game: one percent less height for one
 *       tick was enough for the fast state; half the height for two ticks showed as a flash. The GUI is left
 *       out of both calls ({@link #keepGui()}): with one row less the game would otherwise pick a lower GUI
 *       scale for that tick where the scale is the largest one that fits (height = 240 x scale, for example
 *       scale 9 at 2160 rows), and it would lay an open screen out again.</li>
 *   <li>{@code window}: fullscreen is really toggled and toggled back (what the F11 key does).</li>
 *   <li>{@code off}.</li>
 * </ul>
 * Other settings: {@code voxyResizeRefreshDelayFrames} (frames a new renderer draws first, default 30),
 * {@code voxyResizeRefreshTicks} (how long the other state lasts; default 1, with {@code window} 10),
 * {@code voxyResizeRefreshPixels} (how many pixel rows lower the other height is, default 1; {@code buffers} only)
 * and {@code voxyResizeRefreshFrames} (frames Voxy has to draw at the other size before the real size is
 * reported again, default 3; {@code buffers} only).
 *
 * <p>Why frames are counted as well: the game runs every client tick that is due and then draws one frame
 * ({@code Minecraft.runTick}). After a frame that took longer than a tick (50 ms), two ticks run one after the
 * other with no frame between them. A refresh that only waits one tick would then report the other size and the
 * real size before anything was drawn, and no buffer would be resized at all. So the real size is reported only
 * after the ticks are over and Voxy has set up that many main-view frames with another height than before. At
 * 60 to 90 fps one tick is 3 to 5 frames, which is the case that was tested in game; the default of 3 keeps
 * that. If Voxy draws no such frame within {@value #GIVE_UP_TICKS} ticks (its rendering was switched off, or
 * its render scale hides a one-row change), the real size is reported anyway and the log says so.
 */
public final class ResizeRefresh {
    private static final String MODE_KEY = "voxyResizeRefresh";
    private static final String DELAY_KEY = "voxyResizeRefreshDelayFrames";
    private static final String TICKS_KEY = "voxyResizeRefreshTicks";
    private static final String PIXELS_KEY = "voxyResizeRefreshPixels";
    private static final String FRAMES_KEY = "voxyResizeRefreshFrames";
    private static final int GIVE_UP_TICKS = 40;

    private static boolean failed;
    private static boolean requested;
    private static int ticksLeft = -1;       // >= 0 while the other state is in effect
    private static boolean windowMode;
    private static boolean keepGui;          // true while this class reports a framebuffer size to the game

    private static int voxyHeight = -1;      // height Voxy set up its last main-view frame with, outside a refresh
    private static int heightBefore = -1;    // that height when the other size was reported
    private static int framesNeeded;         // frames Voxy has to draw at another height before the size goes back
    private static int framesSeen;
    private static int waited;               // ticks waited for those frames after the ticks were over

    private static boolean shadowLookedUp;
    private static Method irisShadowActive;

    private ResizeRefresh() {
    }

    /** "buffers", "window" or "off". */
    private static String mode() {
        String value = FixesSettings.get(MODE_KEY, "buffers").trim().toLowerCase(java.util.Locale.ROOT);
        return switch (value) {
            case "window" -> "window";
            case "off", "false" -> "off";
            default -> "buffers";
        };
    }

    /** Frames a new renderer draws before it asks for the refresh, or -1 when the refresh is off. */
    public static int delayFrames() {
        return failed || "off".equals(mode()) ? -1 : number(DELAY_KEY, 30, 1, 100_000);
    }

    /**
     * True while the refresh reports a framebuffer size: {@code Minecraft.resizeGui()} is skipped then, so the GUI
     * scale, an open screen and the mouse position stay as they are.
     */
    public static boolean keepGui() {
        return keepGui;
    }

    /** Reports a framebuffer size to the game the way the window does on a resize event, without the GUI part. */
    private static void report(Window window, int width, int height) {
        keepGui = true;
        try {
            ((WindowInvoker) (Object) window).vanillaFinest$onFramebufferResize(width, height);
        } finally {
            keepGui = false;
        }
    }

    /** True while the other size is reported in {@code buffers} mode: Voxy's frames are counted then. */
    public static boolean holding() {
        return ticksLeft >= 0 && !windowMode;
    }

    /**
     * Called by a Voxy renderer for every main-view frame it sets up while it still counts its first frames or
     * while {@link #holding()} is true, with the height it was given for that frame.
     */
    public static void voxyFrame(int height) {
        if (holding()) {
            if (height != heightBefore) {
                framesSeen++;
            }
        } else {
            voxyHeight = height;
        }
    }

    /** Called by a Voxy renderer when it has drawn its first frames. The refresh itself runs at the next tick. */
    public static void request() {
        requested = true;
    }

    /** Called at the start of every client tick (between two frames). */
    public static void tick(Minecraft mc) {
        if (failed) {
            return;
        }
        try {
            if (ticksLeft >= 0) {
                if (ticksLeft > 0) {
                    ticksLeft--;
                    return;
                }
                // The ticks are over. Without a frame at the other size nothing has been resized yet, so wait
                // for Voxy's frames (see the class comment), but not for ever.
                if (!windowMode && framesSeen < framesNeeded && mc.level != null && waited++ < GIVE_UP_TICKS) {
                    return;
                }
                ticksLeft = -1;
                back(mc);
                return;
            }
            if (!requested) {
                return;
            }
            requested = false;
            String mode = mode();
            if (mc.level == null || "off".equals(mode)) {
                return;
            }
            windowMode = "window".equals(mode);
            int ticks = number(TICKS_KEY, windowMode ? 10 : 1, 1, 200);
            if (windowMode) {
                ((MinecraftInvoker) mc).vanillaFinest$toggleFullscreen();
                VanillaFinestFixes.LOGGER.info("Voxy resize refresh: fullscreen toggled, toggling back in {} tick(s)", ticks);
            } else {
                Window window = mc.getWindow();
                Window.FramebufferSize real = window.queryFramebufferSize();
                int height = Math.max(1, real.height() - number(PIXELS_KEY, 1, 1, 100_000));
                if (height == real.height()) {
                    return;     // a framebuffer one pixel high: there is no other height to report
                }
                heightBefore = voxyHeight;
                framesNeeded = number(FRAMES_KEY, 3, 0, 1000);
                report(window, real.width(), height);
                VanillaFinestFixes.LOGGER.info("Voxy resize refresh: buffers at {}x{} instead of {}x{} for {} tick(s) and {} frame(s)",
                        real.width(), height, real.width(), real.height(), ticks, framesNeeded);
            }
            framesSeen = 0;
            waited = 0;
            ticksLeft = ticks - 1;
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            ticksLeft = -1;
            VanillaFinestFixes.LOGGER.warn("Voxy resize refresh failed; it is off until the game is restarted", e);
        }
    }

    private static void back(Minecraft mc) {
        if (windowMode) {
            ((MinecraftInvoker) mc).vanillaFinest$toggleFullscreen();
            VanillaFinestFixes.LOGGER.info("Voxy resize refresh: done");
            return;
        }
        Window window = mc.getWindow();
        Window.FramebufferSize real = window.queryFramebufferSize();
        report(window, real.width(), real.height());
        if (framesSeen >= framesNeeded) {
            VanillaFinestFixes.LOGGER.info("Voxy resize refresh: done, Voxy drew {} frame(s) at the other size", framesSeen);
        } else {
            VanillaFinestFixes.LOGGER.warn("Voxy resize refresh: done, but Voxy drew only {} of {} frame(s) at the other size "
                    + "(waited {} extra tick(s)); the refresh may have had no effect", framesSeen, framesNeeded, waited);
        }
    }

    /** True while Iris draws its shadow pass (Voxy sets up a separate viewport for it, with the shadow map's size). */
    public static boolean shadowPass() {
        if (!shadowLookedUp) {
            shadowLookedUp = true;
            try {
                irisShadowActive = Class.forName("me.cortex.voxy.client.core.util.IrisUtil").getMethod("irisShadowActive");
            } catch (ReflectiveOperationException | LinkageError e) {
                VanillaFinestFixes.LOGGER.warn("Voxy resize refresh: Voxy's shadow pass check not found; shadow passes are counted as frames", e);
            }
        }
        if (irisShadowActive == null) {
            return false;
        }
        try {
            return (Boolean) irisShadowActive.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static int number(String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(FixesSettings.get(key, Integer.toString(fallback)).trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
