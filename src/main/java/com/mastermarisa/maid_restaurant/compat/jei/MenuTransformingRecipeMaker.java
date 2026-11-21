package com.mastermarisa.maid_restaurant.compat.jei;

import com.google.common.collect.Lists;
import com.mastermarisa.maid_restaurant.crafting.recipe.MenuTransformingRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

import java.util.List;

public class MenuTransformingRecipeMaker {
    public static List<RecipeHolder<CraftingRecipe>> createRecipes() {
        List<RecipeHolder<CraftingRecipe>> recipes = Lists.newArrayList();
        Level level = Minecraft.getInstance().level;
        if (level != null) {
            level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                    .filter(holder -> holder.value() instanceof MenuTransformingRecipe)
                    .map(holder -> {
                        MenuTransformingRecipe recipe = (MenuTransformingRecipe) holder.value();
                        ShapelessRecipe shapeless = new ShapelessRecipe(
                                recipe.getGroup(),
                                recipe.category(),
                                recipe.getResultItem(level.registryAccess()),
                                recipe.getIngredients()
                        );
                        return new RecipeHolder<CraftingRecipe>(holder.id(), shapeless);
                    })
                    .forEach(recipes::add);
        }
        return recipes;
    }

    private MenuTransformingRecipeMaker() {
    }
}
