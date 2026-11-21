package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.crafting.serializer.MenuTransformingRecipeSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MaidRestaurant.MOD_ID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> MENU_TRANSFORMING_SERIALIZER =
            RECIPE_SERIALIZERS.register("menu_transforming", MenuTransformingRecipeSerializer::new);
}
