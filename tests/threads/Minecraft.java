package net.minecraft.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class Minecraft {
    private final Thread owner = Thread.currentThread();
    public LocalPlayer player;
    public ClientLevel level;

    public boolean isSameThread() {
        return Thread.currentThread() == owner;
    }
}
