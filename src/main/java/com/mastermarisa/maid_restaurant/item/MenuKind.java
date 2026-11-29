package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.init.ModItems;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum MenuKind {
    PORTABLE,
    BELL;

    @Nullable
    public static MenuKind of(ItemStack stack) {
        if (stack.is(ModItems.PORTABLE_MENU.get())) {
            return PORTABLE;
        }
        if (stack.is(ModItems.BELL_MENU.get())) {
            return BELL;
        }
        return null;
    }
}
