package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

// FlightHooks validates and instruments the selected target in PerformancePlugin.postApply.
@Pseudo
@Mixin(targets = "betterblockentities.client.render.immediate.blockentity.manager.SpecialBlockEntityManager$ShelfManager", remap = false)
abstract class ShelfSlotsMixin {}
