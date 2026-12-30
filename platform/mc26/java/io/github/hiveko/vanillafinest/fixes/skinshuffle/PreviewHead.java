package io.github.hiveko.vanillafinest.fixes.skinshuffle;

import java.lang.reflect.Method;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.util.Mth;

/**
 * The head angles of a player preview that is drawn without an entity behind it (Skin Shuffle's preview
 * on the title screen, in the pause menu and in its own screens).
 *
 * <p>Skin Shuffle fills in a player render state by hand: the head angles that follow the mouse are in
 * that state, and the game's own player model reads them there. With Entity Model Features and a
 * resource pack that animates the player model, the head is turned by the pack's animation instead,
 * which asks Entity Model Features for "head_yaw" and "head_pitch". Entity Model Features only knows
 * those for states that were made from an entity; for Skin Shuffle's state it answers 0, so the head
 * looks straight ahead. While such a preview is being drawn, this class holds its state, and the two
 * questions are answered from it.
 */
public final class PreviewHead {
    /** The frame length (seconds) animations get for such a preview: one frame at 60 a second, always. */
    public static final float FRAME_TIME = 1f / 60f;
    /** The age (ticks) animations get for such a preview: fixed, and young enough for "just appeared" rules. */
    public static final float AGE = 0.5f;

    private static LivingEntityRenderState current;
    private static Method etfState;
    private static boolean etfChecked;

    private PreviewHead() {}

    /** Called before a picture-in-picture element is drawn. */
    public static void begin(Object pipState) {
        // Only the picture renderer owns the preview and its optional ETF lookup.
        if (!RenderSystem.isOnRenderThread()) return;
        current = null;
        if (pipState instanceof GuiEntityRenderState gui
                && gui.renderState() instanceof LivingEntityRenderState living
                && !madeFromEntity(living)) {
            current = living;
        }
    }

    /** Called after it was drawn. */
    public static void end() {
        if (RenderSystem.isOnRenderThread()) current = null;
    }

    /** True while a preview without an entity is being drawn. */
    public static boolean active() {
        return RenderSystem.isOnRenderThread() && current != null;
    }

    public static float yaw() {
        return active() ? Mth.wrapDegrees(current.yRot) : 0f;
    }

    public static float pitch() {
        return active() ? current.xRot : 0f;
    }

    /**
     * True when Entity Texture Features has an entity for this state (then Entity Model Features knows
     * the head angles itself), and also when that cannot be found out, so nothing is changed.
     */
    private static boolean madeFromEntity(EntityRenderState state) {
        try {
            if (!etfChecked) {
                etfChecked = true;
                etfState = EntityRenderState.class.getMethod("etf$getState");
            }
            return etfState == null || etfState.invoke(state) != null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            etfState = null;
            return true;
        }
    }
}
