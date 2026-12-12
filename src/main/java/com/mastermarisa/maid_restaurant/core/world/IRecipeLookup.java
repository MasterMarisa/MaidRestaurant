package com.mastermarisa.maid_restaurant.core.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

import org.jetbrains.annotations.Nullable;

public interface IRecipeLookup {
    @Nullable
    Recipe<?> byKey(ResourceLocation id);

    HolderLookup.Provider registries();
}
