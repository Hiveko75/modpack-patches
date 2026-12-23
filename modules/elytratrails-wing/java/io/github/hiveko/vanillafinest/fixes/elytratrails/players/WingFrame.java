package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

/** A single-use slot, open only inside one top-level world extraction. */
public final class WingFrame<S> {
    private int depth;
    private boolean captured;
    private final PlayerRules.Extraction<S> slot = new PlayerRules.Extraction<>();

    public void enter() {
        slot.clear();
        captured = depth++ != 0;
    }

    public void leave() {
        slot.clear();
        captured = true; // nested views also invalidate the parent
        --depth;
    }

    public void offer(Object world, Object player, Object renderer, float tick, S state) {
        if (depth != 1 || captured) {
            slot.clear();
            return;
        }
        captured = true;
        if (world != null && player != null && renderer != null && Float.isFinite(tick)) {
            slot.remember(world, player, renderer, tick, state);
        }
    }

    public S take(Object world, Object player, Object renderer, float tick) {
        return depth == 1 ? slot.take(world, player, renderer, tick) : null;
    }
}
