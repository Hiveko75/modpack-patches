package io.github.hiveko.vanillafinest.fixes.mixin.atmospherics;

import io.github.hiveko.vanillafinest.fixes.VanillaFinestFixes;
import io.github.hiveko.vanillafinest.fixes.atmospherics.MistShaderPack;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Only decorate this mod's entry in its own client namespace, once when the resource stack is assembled. */
@Mixin(FallbackResourceManager.class)
public abstract class MistShaderPackMixin {
    @Shadow @Final private PackType type;
    @Shadow @Final private String namespace;

    @ModifyVariable(method = "pushInternal", at = @At("HEAD"), argsOnly = true)
    private PackResources modpackPatches$mistShader(PackResources pack) {
        if (type != PackType.CLIENT_RESOURCES || !VanillaFinestFixes.MOD_ID.equals(namespace)
                || pack == null || !namespace.equals(pack.packId())) return pack;
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getVanillaPackResources() == null) return pack;
        return MistShaderPack.attach(pack, client.getVanillaPackResources().fullResources());
    }
}
