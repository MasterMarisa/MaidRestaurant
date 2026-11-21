package com.mastermarisa.maid_restaurant.datagen.recipe;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

public class ShapelessRecipeProvider extends ModRecipeProvider {
    public ShapelessRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.COOKING_GUIDE.get(), 1)
                .requires(Items.PAPER)
                .requires(Items.CARROT)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.UNBOUND_MENU.get(), 1)
                .requires(Items.WRITABLE_BOOK)
                .requires(ModItems.COOKING_GUIDE.get(), 3)
                .unlockedBy("has_cooking_guide", has(ModItems.COOKING_GUIDE.get()))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RESTAURANT_MANUAL.get(), 1)
                .requires(Items.BOOK)
                .requires(ModItems.COOKING_GUIDE.get())
                .unlockedBy("has_book", has(Items.BOOK))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RESTOCK_ORDER.get(), 1)
                .requires(ModItems.COOKING_GUIDE.get())
                .requires(Items.INK_SAC)
                .unlockedBy("has_ink_sac", has(Items.INK_SAC))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RESTAURANT_CORE.get(), 1)
                .requires(Items.IRON_INGOT, 2)
                .requires(Items.CHEST)
                .requires(ModItems.COOKING_GUIDE.get())
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.CUBOID_ZONE_DEFINITION.get())
                .requires(Items.PAPER)
                .requires(Items.LIGHT_BLUE_DYE)
                .requires(Items.CHEST)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.POINTSET_ZONE_DEFINITION.get())
                .requires(Items.PAPER)
                .requires(Items.LIGHT_BLUE_DYE)
                .requires(ItemTags.WOODEN_BUTTONS)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.COOKING_GUIDE.get())
                .requires(ModItems.COOKING_GUIDE.get())
                .unlockedBy("has_cooking_guide", has(ModItems.COOKING_GUIDE.get()))
                .save(recipeOutput, MaidRestaurant.modLoc("cooking_guide_clear_nbt"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.UNBOUND_MENU.get())
                .requires(ModItems.UNBOUND_MENU.get())
                .unlockedBy("has_unbound_menu", has(ModItems.UNBOUND_MENU.get()))
                .save(recipeOutput, MaidRestaurant.modLoc("unbound_menu_clear_nbt"));
    }
}
