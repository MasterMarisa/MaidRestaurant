package com.mastermarisa.maid_restaurant.crafting.recipe;

import com.mastermarisa.maid_restaurant.data.menu.MenuData;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModRecipes;
import com.mastermarisa.maid_restaurant.init.tag.TagMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

public class MenuTransformingRecipe extends ShapelessRecipe {
    public MenuTransformingRecipe(String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients) {
        super(group, category, result, ingredients);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack itemstack = findMenuItem(input);
        ItemStack result = this.getResultItem(registries).copy();
        if (!itemstack.isEmpty()) {
            MenuData.setEntries(result, MenuData.getEntries(itemstack));
            RestaurantKey.copy(itemstack, result);
        }
        return result;
    }

    private static ItemStack findMenuItem(CraftingInput input) {
        for (int i = 0; i < input.size(); ++i) {
            ItemStack itemstack = input.getItem(i);
            if (itemstack.is(TagMod.MENU_ITEM)) {
                return itemstack;
            }
        }

        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MENU_TRANSFORMING_SERIALIZER.get();
    }
}
