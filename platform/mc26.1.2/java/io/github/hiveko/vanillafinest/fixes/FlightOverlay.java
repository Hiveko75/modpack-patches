package io.github.hiveko.vanillafinest.fixes;

import net.minecraft.client.Minecraft;

final class FlightOverlay {
    private FlightOverlay() {}

    static boolean visible(Minecraft client) {
        return client.getOverlay() != null;
    }
}
