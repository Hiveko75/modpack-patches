package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.PacketLight;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = LevelChunk.class, remap = false)
abstract class PacketLightMixin {
    @Redirect(method = "replaceWithPacketData(Lnet/minecraft/network/FriendlyByteBuf;Ljava/util/Map;Ljava/util/function/Consumer;)V",
            allow = 1, at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/LevelChunk;initializeLightSources()V"))
    private void vfpPerf$packetLight(LevelChunk chunk) {
        if (chunk.getLevel() instanceof ClientLevel && (Object) chunk.getSkyLightSources() instanceof PacketLight scan) {
            scan.vfpPerf$initialize(chunk);
        } else {
            chunk.initializeLightSources();
        }
    }
}
