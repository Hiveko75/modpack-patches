package io.github.hiveko.vanillafinest.fixes.elytratrails;

import java.lang.ref.WeakReference;

import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.config.pack.TrailPackConfigManager;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One wing query when a world is entered (Elytra Contrails 1.4.9 and later).
 *
 * <p>The first wing query of a game session is slow: the mod's sampler and the game's code for drawing a player
 * into a private list are used for the first time. Left alone, that happens on the first frames of the first
 * glide. Here it happens once, in the first three seconds after the player appears in a world, when the game is
 * still settling anyway, and only if the player has an elytra on or in the inventory. The query goes to a
 * sampler made for it and thrown away, so nothing of the mod's own state is touched: no trail, no cache, no
 * list of this frame.
 *
 * <p>Once it has run, it never runs again in this session. When it does not apply (no elytra, spectator, already
 * gliding, Customizable Player Models installed, whose model store the query would reset), it is decided again
 * for the next player the game creates: the next world, dimension or respawn.
 *
 * <p>Two of the game's classes that the armor layer needs are loaded by name on the same occasion, without
 * running their start-up code, where they exist under these names (Minecraft 26.x; both from 26.3 on). They were
 * loaded by the armor layer in the wing query before {@link WingQuery} left that layer out. The time this
 * saves was measured on 26.3 only, by the author of the test code this is based on; not here.
 *
 * <p>Switch for comparing, in config/modpack-patches.properties: {@value #KEY}=false.
 */
public final class WorldEntryWarmUp {
    public static final String KEY = "elytratrails.world_entry_warm_up";

    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");
    /** A player object younger than this has just entered the world (3 seconds). */
    private static final int ENTRY_TICKS = 60;
    private static final String[] ARMOR_CLASSES = {
            "net.minecraft.client.resources.palette.PalettedTextureManager$Slot",
            "net.minecraft.client.renderer.SpriteCoordinateExpander"
    };
    private static final boolean CPM = FabricLoader.getInstance().isModLoaded("cpm");
    private static final SettingSwitch ENABLED = new SettingSwitch(KEY);

    private static boolean done;
    private static WeakReference<LocalPlayer> decidedFor = new WeakReference<>(null);

    private WorldEntryWarmUp() {}

    /**
     * True once per session, on the frame the wing query should be run for {@code minecraft.player}. Costs a few
     * field reads on every other frame.
     */
    public static boolean due(Minecraft minecraft) {
        // A worker gathering trails must not consume the client's one decision for this player.
        if (!minecraft.isSameThread() || done) return false;
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || decidedFor.get() == player) return false;
        decidedFor = new WeakReference<>(player);
        if (CPM || player.tickCount > ENTRY_TICKS || !player.isAlive() || player.isSpectator()
                || player.isFallFlying() || ElytraTrailsClient.getConfig() == null || !hasElytra(player)
                || !ENABLED.on()) {
            return false;
        }
        done = true;
        decidedFor = new WeakReference<>(null);
        loadArmorClasses();
        return true;
    }

    /** Called after the query: how long it took, or why it failed (then the mod's own first query is as slow as ever). */
    public static void ran(long startNanos, Throwable failure) {
        if (failure != null) {
            LOGGER.warn("Elytra Contrails: the wing query at world entry failed; nothing else changes", failure);
        } else {
            LOGGER.info("Elytra Contrails: first wing query run at world entry ({} ms)",
                    (System.nanoTime() - startNanos) / 1_000_000L);
        }
    }

    /** Use the same settings as gatherPlayerTrails. Discard the result, including empty-model hints. */
    public static void probeBody(Minecraft minecraft, WingTipSampler probe) {
        if (!Boolean.parseBoolean(FixesSettings.get("flight.contrails_body", "false"))
                || !ModuleCheck.matches("elytratrails.model") || !ElytraTrailsClient.getConfig().emfSupport
                || !FabricLoader.getInstance().isModLoaded("entity_model_features")) return;
        long start = System.nanoTime();
        try {
            var settings = TrailPackConfigManager.getDefaultEntitySettings(minecraft.player);
            if (settings == null) return;
            probe.getEntityTrailEmitterPositions(minecraft.player,
                    minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), settings);
            LOGGER.info("Contrails body and equipment warm-up took {} us", (System.nanoTime() - start) / 1000);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Skipping optional Contrails body warm-up", e);
        }
    }

    private static boolean hasElytra(LocalPlayer player) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(Items.ELYTRA)) return true;
        }
        return false;
    }

    private static void loadArmorClasses() {
        ClassLoader loader = WorldEntryWarmUp.class.getClassLoader();
        for (String name : ARMOR_CLASSES) {
            try {
                Class.forName(name, false, loader);
            } catch (ClassNotFoundException | LinkageError e) {
                // not in this Minecraft version, or under another name: nothing to load
            }
        }
    }
}
