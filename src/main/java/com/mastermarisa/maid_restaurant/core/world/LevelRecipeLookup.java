package com.mastermarisa.maid_restaurant.core.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

public final class LevelRecipeLookup implements IRecipeLookup {
    private final RecipeManager recipeManager;
    private final HolderLookup.Provider registries;

    private LevelRecipeLookup(RecipeManager recipeManager, HolderLookup.Provider registries) {
        this.recipeManager = recipeManager;
        this.registries = registries;
    }

    public static LevelRecipeLookup of(Level level) {
        return new LevelRecipeLookup(level.getRecipeManager(), level.registryAccess());
    }

    @Override
    @Nullable
    public Recipe<?> byKey(ResourceLocation id) {
        return recipeManager.byKey(id).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null);
    }

    @Override
    public HolderLookup.Provider registries() {
        return registries;
    }
}
