package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.mixin.performance.SectionCenterAccessor;
import net.minecraft.client.RotatingSectionStorage;
import net.minecraft.client.SectionUpdateTracker.SectionDirtyState;
import net.minecraft.core.SectionPos;

/** Fast path for a one-section move of the camera's fixed-height dirty-state grid. */
public final class CameraSections {
    private CameraSections() {}

    public static boolean reposition(RotatingSectionStorage<SectionDirtyState> grid, SectionPos next) {
        if (grid.getClass() != RotatingSectionStorage.class || !(grid instanceof SectionCenterAccessor access))
            return grid.repositionCenter(next);
        SectionPos old = grid.centerSectionPos();
        if (next.equals(old)) return false;
        int radius = grid.radius();
        // Keep initialization, jumps and unknown dimensions on the game's full walk.
        long dx = (long) next.x() - old.x(), dz = (long) next.z() - old.z();
        if (old.x() == Integer.MIN_VALUE || radius < 1 || radius > 32
                || Math.abs(dx) > 1 || Math.abs(dz) > 1 || Math.abs((long)next.y() - old.y()) > 1)
            return grid.repositionCenter(next);

        // Physical slots are floorMod(world coordinate, width). The old center must
        // stay in place until the last lookup. Height never wraps relative to the camera.
        if ((dx != 0 || dz != 0) && !moveEdges(grid, old, next, radius, dx, dz)) return grid.repositionCenter(next);
        access.vfpPerf$setCameraCenter(next);
        return true;
    }

    private static boolean moveEdges(RotatingSectionStorage<SectionDirtyState> grid, SectionPos old, SectionPos next, int radius, long dx, long dz) {
        int width = 2 * radius + 1;
        int edgeX = dx == 0 ? -1 : Math.floorMod(next.x() + (int)dx * radius, width);
        int edgeZ = dz == 0 ? -1 : Math.floorMod(next.z() + (int)dz * radius, width);
        int minX = old.x() - radius, minZ = old.z() - radius;
        for (int ix = 0; ix < width; ix++) {
            boolean enteringX = ix == edgeX;
            if (!enteringX && edgeZ < 0) continue;
            int x = minX + Math.floorMod(ix - minX, width);
            int newX = enteringX ? x + (int)dx * width : x;
            // Walk in vanilla slot order, visiting a diagonal corner only once.
            int end = enteringX ? width : edgeZ + 1;
            for (int iz = enteringX ? 0 : edgeZ; iz < end; iz++) {
                int z = minZ + Math.floorMod(iz - minZ, width);
                int newZ = iz == edgeZ ? z + (int)dz * width : z;
                if (!moveColumn(grid, x, z, newX, newZ)) return false;
            }
        }
        return true;
    }

    private static boolean moveColumn(RotatingSectionStorage<SectionDirtyState> grid, int x, int z, int newX, int newZ) {
        for (int y = grid.minY(); y <= grid.maxY(); y++) {
            var value = grid.getValue(x, y, z);
            if (value == null || value.getClass() != SectionDirtyState.class
                    || value.getSectionNode() != SectionPos.asLong(x, y, z)) {
                // Center is still old. Vanilla skips slots already moved to their final position.
                return false;
            }
            value.setSectionNode(SectionPos.asLong(newX, y, newZ));
        }
        return true;
    }
}
