package io.github.hiveko.vanillafinest.fixes.mixin.performance;

import io.github.hiveko.vanillafinest.fixes.performance.CameraSections;
import net.minecraft.client.RotatingSectionStorage;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SectionUpdateTracker.class, remap = false)
abstract class CameraSectionsMixin {
    // Limit this to the dirty-state grid. ViewArea owns a different kind of storage.
    @Redirect(method = "repositionCamera(Lnet/minecraft/core/SectionPos;)V", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/RotatingSectionStorage;"
                    + "repositionCenter(Lnet/minecraft/core/SectionPos;)Z"))
    private boolean vfpPerf$cameraMove(RotatingSectionStorage<SectionUpdateTracker.SectionDirtyState> grid,
                                        SectionPos next) {
        return CameraSections.reposition(grid, next);
    }
}
