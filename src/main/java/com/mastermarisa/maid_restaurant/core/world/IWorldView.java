package com.mastermarisa.maid_restaurant.core.world;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

public interface IWorldView {
    int held(Ingredient ingredient);

    List<ItemStack> stacks();
}
