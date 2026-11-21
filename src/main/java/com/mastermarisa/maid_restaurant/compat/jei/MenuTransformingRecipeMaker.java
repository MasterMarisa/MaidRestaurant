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
    /**
     * 1.21.1 的 JEI 合成配方类型是 {@code RecipeType<RecipeHolder<CraftingRecipe>>}，
     * 且原版配方不再自带 id（id 由 {@link RecipeHolder} 携带），因此这里以原 holder 的 id 重建一份普通无序配方。
     */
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
