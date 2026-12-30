package io.github.hiveko.vanillafinest.fixes.elytratrails;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * The wing query without the armor layer (Elytra Contrails 1.4.9 and later).
 *
 * <p>To find the wing tips, Elytra Contrails has the game draw the flying player a second time, into a list of
 * its own, and then looks in that list for the elytra model only. The game's armor layer adds nothing to that
 * search, but it is drawn all the same: helmet, chestplate slot, leggings, boots, with their trims and glint.
 * While that private draw runs ({@link #enter}), the player's layer loop gets the layers without the armor
 * layer.
 *
 * <p>What stays as it is: every other layer, the draw on screen (it never comes through here), armor layers of
 * another class (a mod's own), a player renderer that has no wings layer of the game's own class (then
 * something else draws the wings and may need the rest), and the mod's separate player model search for EMF
 * trail emitters, which is another draw and may need the armor.
 *
 * <p>Read from the code, not measured here. Switch for comparing, in config/modpack-patches.properties:
 * {@value #KEY}=false draws the armor layer in the wing query again.
 */
public final class WingQuery {
    public static final String KEY = "elytratrails.wing_query_without_armor";

    private static final SettingSwitch ENABLED = new SettingSwitch(KEY);

    /**
     * The render state the mod's private draw is drawing now, null outside it. Set and read on the render thread;
     * any other thread drawing an entity compares it with its own state, which is never this one.
     */
    private static EntityRenderState drawing;

    private WingQuery() {}

    /** The private draw of this state begins; returns what to give {@link #leave} when it ends. */
    public static EntityRenderState enter(EntityRenderState state) {
        EntityRenderState before = drawing;
        drawing = state;
        return before;
    }

    public static void leave(EntityRenderState before) {
        drawing = before;
    }

    /** The layers to loop over for this state: all of them, or all but the armor layer in the wing query. */
    public static <T> List<T> layers(List<T> layers, LivingEntityRenderState state) {
        if (drawing != state || !(state instanceof AvatarRenderState) || !ENABLED.on()) return layers;
        // Keep both passes indexed to avoid creating iterators for every wing query.
        boolean wings = false;
        int armor = 0;
        for (int i = 0; i < layers.size(); i++) {
            Class<?> type = layers.get(i).getClass();
            if (type == WingsLayer.class) wings = true;
            else if (type == HumanoidArmorLayer.class) armor++;
        }
        if (!wings || armor == 0) return layers;
        List<T> kept = new ArrayList<>(layers.size() - armor);
        for (int i = 0; i < layers.size(); i++) {
            T layer = layers.get(i);
            if (layer.getClass() != HumanoidArmorLayer.class) kept.add(layer);
        }
        return kept;
    }
}
