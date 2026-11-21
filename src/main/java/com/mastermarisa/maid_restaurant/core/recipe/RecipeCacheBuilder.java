package com.mastermarisa.maid_restaurant.core.recipe;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.uitls.IngredientUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class RecipeCacheBuilder {
    // 配方ID -> 堆叠处理过的 Ingredient 列表
    private static final ConcurrentHashMap<ResourceLocation, List<IngredientStack>> INGREDIENT_STACK_MAP;
    // Ingredient -> 输出匹配 Ingredient 的配方ID
    public static final ConcurrentHashMap<Ingredient, List<ResourceLocation>> MATCHED_RECIPE_MAP;

    public static void buildCache(RecipeManager recipeManager, HolderLookup.Provider registries) {
        INGREDIENT_STACK_MAP.clear();
        for (var capability : CapabilityRegistry.getAll()) {
            for (RecipeHolder<?> holder : getAllRecipesFor(recipeManager, capability.getRecipeType())) {
                Recipe<?> recipe = holder.value();
                boolean valid = true;
                List<IngredientStack> stacks = new ArrayList<>();
                List<Ingredient> ingredients = capability.getRequiredIngredients(recipe);
                for (Ingredient ingredient : ingredients) {
                    if (ingredient.getItems().length == 0) {
                        valid = false;
                        break;
                    }
                    boolean matched = false;
                    for (IngredientStack stack : stacks) {
                        if (stack.is(ingredient)) {
                            stack.setCount(stack.getCount() + 1);
                            matched = true;
                            break;
                        }
                    }
                    if (!matched) {
                        stacks.add(new IngredientStack(ingredient));
                    }
                }
                if (valid) {
                    INGREDIENT_STACK_MAP.put(holder.id(), stacks);
                }
            }
        }

        MATCHED_RECIPE_MAP.clear();
        List<RecipeHolder<?>> recipeList = new ArrayList<>();
        for (var capability : CapabilityRegistry.getAll()) {
            recipeList.addAll(getAllRecipesFor(recipeManager, capability.getRecipeType()));
        }
        for (List<IngredientStack> stacks : INGREDIENT_STACK_MAP.values()) {
            for (IngredientStack stack : stacks) {
                if (MATCHED_RECIPE_MAP.containsKey(stack.getIngredient())) {
                    continue;
                }

                List<ResourceLocation> ids = new ArrayList<>();
                for (RecipeHolder<?> holder : recipeList) {
                    if (stack.test(holder.value().getResultItem(registries))) {
                        ids.add(holder.id());
                    }
                }
                if (!ids.isEmpty()) {
                    MATCHED_RECIPE_MAP.put(stack.getIngredient(), ids);
                }
            }
        }

        MaidRestaurant.LOGGER.info("Successfully Loaded Recipe Cache With %d Entries.".formatted(MATCHED_RECIPE_MAP.size()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static List<RecipeHolder<?>> getAllRecipesFor(RecipeManager recipeManager, RecipeType<?> recipeType) {
        return (List<RecipeHolder<?>>) (List) recipeManager.getAllRecipesFor((RecipeType) recipeType);
    }

    public static List<IngredientStack> getIngredientStacks(ResourceLocation resourceLocation) {
        return INGREDIENT_STACK_MAP.getOrDefault(resourceLocation, List.of());
    }

    public static boolean isBuilt() {
        return !INGREDIENT_STACK_MAP.isEmpty();
    }

    @Nullable
    public static IngredientStack findStack(ResourceLocation recipeId, Ingredient ingredient) {
        for (var stack : getIngredientStacks(recipeId)) {
            if (IngredientUtil.equals(stack.getIngredient(), ingredient)) {
                return stack;
            }
        }
        return null;
    }

    static  {
        INGREDIENT_STACK_MAP = new ConcurrentHashMap<>();
        MATCHED_RECIPE_MAP = new ConcurrentHashMap<>();
    }
}
