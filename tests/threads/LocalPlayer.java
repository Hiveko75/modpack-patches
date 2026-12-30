package net.minecraft.client.player;

import net.minecraft.world.entity.Entity;

public final class LocalPlayer extends Entity {
    public int tickCount;
    public int aliveChecks;
    public boolean alive = true;
    public boolean spectator;

    public boolean isAlive() {
        aliveChecks++;
        return alive;
    }

    public boolean isSpectator() {
        return spectator;
    }

    // Stop before inventory access and pipeline setup.
    public boolean isFallFlying() {
        return true;
    }
}
