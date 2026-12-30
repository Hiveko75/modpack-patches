package net.minecraft.client;

public final class KeyMapping {
    public int polls;

    public boolean consumeClick() {
        polls++;
        return false;
    }
}
