package io.github.hiveko.vanillafinest.fixes.performance;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

public final class SlotScan {
    private SlotScan() {}

    // -1 resumes the original iterator with the very same list.
    public static int inspect(NonNullList<ItemStack> items, int expected) {
        if (items == null || items.getClass() != NonNullList.class || items.size() != expected) return -1;
        for (int i = 0; i < expected; i++) {
            if (items.get(i) != ItemStack.EMPTY) return 1;
        }
        return 0;
    }
}
