package com.mastermarisa.maid_restaurant.core.world;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class CountedItem {
    private final ItemStack stack;
    private final int count;

    private CountedItem(ItemStack stack, int count) {
        this.stack = stack;
        this.count = count;
    }

    public static CountedItem of(ItemStack stack) {
        return new CountedItem(stack, stack.getCount());
    }

    public static CountedItem of(ItemStack stack, int count) {
        return new CountedItem(stack, count);
    }

    public boolean matches(Ingredient ingredient) {
        return ingredient.test(this.stack);
    }

    public int count() {
        return this.count;
    }
}
