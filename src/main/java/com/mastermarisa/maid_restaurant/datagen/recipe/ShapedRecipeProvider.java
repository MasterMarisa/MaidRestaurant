package com.mastermarisa.maid_restaurant.datagen.recipe;

import com.mastermarisa.maid_restaurant.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

public class ShapedRecipeProvider extends ModRecipeProvider {
    public ShapedRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.CHEF_LICENSE.get())
                .pattern(" A ")
                .pattern("ABA")
                .pattern(" A ")
                .define('A', Items.WHITE_WOOL)
                .define('B', ModItems.COOKING_GUIDE.get())
                .unlockedBy("has_cooking_guide", has(ModItems.COOKING_GUIDE.get()))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.WAITER_LICENSE.get())
                .pattern(" A ")
                .pattern("ABA")
                .pattern(" A ")
                .define('A', Items.IRON_INGOT)
                .define('B', ModItems.COOKING_GUIDE.get())
                .unlockedBy("has_cooking_guide", has(ModItems.COOKING_GUIDE.get()))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.ORDER_BELL.get())
                .pattern(" A ")
                .pattern("ABA")
                .pattern("BBB")
                .define('A', Items.GOLD_INGOT)
                .define('B', ItemTags.LOGS)
                .unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT))
                .save(recipeOutput);
    }
}
