package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import org.objectweb.asm.tree.ClassNode;

/** Targets with Better Block Entities slot scans and camera sections. */
abstract class SlotSelection extends Performance26 {
    private static final String BBE = "betterblockentities/client/render/immediate/blockentity/manager/SpecialBlockEntityManager$";

    @Override final void selectCamera(PerformanceOptions plan) {
        add(plan.cameraSections(), "CameraSectionsMixin", "SectionCenterAccessor");
    }

    @Override final boolean supportsSlots() {
        return flag("bbeSlots", true) && matches("betterblockentities", PerformancePins.SLOTS.versions(),
                BBE + "ShelfManager.class", PerformancePins.SLOTS.managers().shelf(),
                BBE + "CampfireManager.class", PerformancePins.SLOTS.managers().campfire())
                && matches("minecraft", PerformancePins.GAME,
                "net/minecraft/core/NonNullList.class", PerformancePins.SLOTS.entities().nonNullList(),
                "net/minecraft/world/level/block/entity/ShelfBlockEntity.class",
                PerformancePins.SLOTS.entities().shelf(),
                "net/minecraft/world/level/block/entity/CampfireBlockEntity.class",
                PerformancePins.SLOTS.entities().campfire());
    }

    @Override protected boolean applyLayout(String name, ClassNode node) {
        return switch (name) {
            case "ShelfSlotsMixin" -> FlightHooks.slots(node, "Shelf", 3);
            case "CampfireSlotsMixin" -> FlightHooks.slots(node, "Campfire", 4);
            default -> super.applyLayout(name, node);
        };
    }
}
