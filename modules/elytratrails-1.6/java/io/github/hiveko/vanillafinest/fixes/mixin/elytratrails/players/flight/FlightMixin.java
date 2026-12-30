package io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.flight;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dbrighthd.elytratrails.network.ClientPlayerConfigStore;
import dbrighthd.elytratrails.rendering.TrailManager;
import dbrighthd.elytratrails.util.FlashBackUtil;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.Counts;
import io.github.hiveko.vanillafinest.fixes.elytratrails.players.PlayerRules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;

@Mixin(TrailManager.class)
public abstract class FlightMixin {
    @WrapOperation(method = "gatherPlayerTrails", at = @At(value = "INVOKE",
            target = "Ljava/lang/Iterable;iterator()Ljava/util/Iterator;"), allow = 1)
    private Iterator<Entity> vf$ready(Iterable<Entity> players, Operation<Iterator<Entity>> original) {
        // Fixes supplies level.players(). Avoid a wrapper allocation in a one-player world.
        if (players instanceof List<?> list && list.size() == 1 && list.get(0) instanceof Avatar player)
            return vf$keep(player) ? original.call(players) : Collections.emptyIterator();
        return PlayerRules.filter(original.call(players), this::vf$keep);
    }

    @Unique
    private boolean vf$keep(Entity entity) {
        if (!(entity instanceof Avatar player)) return true;
        boolean flying = player.isFallFlying();
        if (flying) return true;
        boolean server = ClientPlayerConfigStore.serverTrailsEnabled;
        var local = Minecraft.getInstance().player;
        if (!PlayerRules.grounded(player.getId() == (local == null ? 0 : local.getId()), server,
                !server && FlashBackUtil.isInReplay(), flying)) return true;
        // The original invalid-flight branch does precisely this, even for an already stopped trail.
        ((TrailManager) (Object) this).stopTrail(player.getId());
        if (Counts.ON) Counts.groundedPlayer();
        return false;
    }
}
