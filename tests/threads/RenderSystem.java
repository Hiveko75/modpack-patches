package com.mojang.blaze3d.systems;

public final class RenderSystem {
    private static final Thread OWNER = Thread.currentThread();

    private RenderSystem() {}

    public static boolean isOnRenderThread() {
        return Thread.currentThread() == OWNER;
    }
}
