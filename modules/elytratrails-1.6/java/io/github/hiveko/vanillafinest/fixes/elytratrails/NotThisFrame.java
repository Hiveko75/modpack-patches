package io.github.hiveko.vanillafinest.fixes.elytratrails;

import dbrighthd.elytratrails.rendering.WingTipSampler;

import java.util.List;

/**
 * Elytra Contrails 1.6.x: the answer of a wing query that was left out ({@link FirstPersonSnap}).
 * It is the answer the mod gives itself while the wings are still unfolding: not valid on this
 * frame, no emitters. One object for every skipped frame; nothing in it can be changed.
 */
public final class NotThisFrame {
    public static final WingTipSampler.PlayerEmitters ANSWER = new WingTipSampler.PlayerEmitters(false, List.of());

    private NotThisFrame() {}
}
