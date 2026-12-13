package com.mastermarisa.maid_restaurant.guard;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.CookResult;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class GuardedCookCapability implements ICookCapability, GuardedEntry {
    private static final int FALLBACK_TICK_INTERVAL = 20;

    private final ICookCapability delegate;
    private final CompatHealth health;
    private final ResourceLocation id;
    private final RecipeType<?> recipeType;

    private GuardedCookCapability(ICookCapability delegate, ResourceLocation id, RecipeType<?> recipeType) {
        this.delegate = delegate;
        this.health = new CompatHealth("cook capability " + id, UnavailableEntry.cook(id));
        this.id = id;
        this.recipeType = recipeType;
    }

    @Nullable
    public static ICookCapability wrap(@Nullable ICookCapability capability) {
        if (capability == null) {
            return null;
        }
        if (capability instanceof GuardedCookCapability guarded) {
            return guarded;
        }

        String owner = "cook capability " + capability.getClass().getName();
        ResourceLocation id;
        RecipeType<?> recipeType;
        try {
            id = capability.getID();
            recipeType = capability.getRecipeType();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.reject(owner, "resolve its id and recipe type", throwable,
                    UnavailableEntry.unknown(UnavailableEntry.Kind.COOK, capability.getClass().getSimpleName()));
            return null;
        }
        if (id == null || recipeType == null) {
            CompatGuard.reject(owner, "resolve its id and recipe type",
                    new IllegalStateException("getID() or getRecipeType() returned null"),
                    UnavailableEntry.unknown(UnavailableEntry.Kind.COOK, capability.getClass().getSimpleName()));
            return null;
        }
        return new GuardedCookCapability(capability, id, recipeType);
    }

    @Override
    public boolean isQuarantined() {
        return health.isQuarantined();
    }

    @Override
    public ResourceLocation getID() {
        return id;
    }

    @Override
    public RecipeType<?> getRecipeType() {
        return recipeType;
    }

    @Override
    public ItemStack getIcon() {
        if (health.isQuarantined()) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack icon = delegate.getIcon();
            return icon == null ? ItemStack.EMPTY : icon;
        } catch (Throwable throwable) {
            fail("getIcon", throwable);
            return ItemStack.EMPTY;
        }
    }

    @Override
    public List<Ingredient> getRequiredIngredients(Recipe<?> recipe) {
        if (health.isQuarantined()) {
            return List.of();
        }
        try {
            List<Ingredient> ingredients = delegate.getRequiredIngredients(recipe);
            return sanitizeIngredients(ingredients);
        } catch (Throwable throwable) {
            fail("getRequiredIngredients", throwable);
            try {
                return sanitizeIngredients(ICookCapability.super.getRequiredIngredients(recipe));
            } catch (Throwable fallbackFailure) {
                CompatGuard.rethrowIfFatal(fallbackFailure);
                return List.of();
            }
        }
    }

    @Override
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, HolderLookup.Provider registries) {
        if (health.isQuarantined()) {
            return Math.max(1, stack.getCount());
        }
        try {
            return delegate.getIngredientCount(recipe, output, stack, registries);
        } catch (Throwable throwable) {
            fail("getIngredientCount", throwable);
            try {
                return ICookCapability.super.getIngredientCount(recipe, output, stack, registries);
            } catch (Throwable fallbackFailure) {
                CompatGuard.rethrowIfFatal(fallbackFailure);
                return Math.max(1, stack.getCount());
            }
        }
    }

    @Override
    public List<CountedItem> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
        if (health.isQuarantined()) {
            return List.of();
        }
        try {
            List<CountedItem> inputs = delegate.getExistedInputs(level, pos, node);
            return sanitizeInputs(inputs);
        } catch (Throwable throwable) {
            fail("getExistedInputs", throwable);
            return List.of();
        }
    }

    @Override
    @Nullable
    public BlockPos searchWorkBlock(ServerLevel level, AbstractZone zone, EntityMaid maid) {
        if (health.isQuarantined()) {
            return null;
        }
        try {
            return delegate.searchWorkBlock(level, zone, maid);
        } catch (Throwable throwable) {
            fail("searchWorkBlock", throwable);
            return null;
        }
    }

    @Override
    public boolean isValidWorkBlock(ServerLevel level, BlockPos pos) {
        if (health.isQuarantined()) {
            return false;
        }
        try {
            return delegate.isValidWorkBlock(level, pos);
        } catch (Throwable throwable) {
            fail("isValidWorkBlock", throwable);
            return false;
        }
    }

    @Override
    public CookResult cookTick(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        if (health.isQuarantined()) {
            return CookResult.INTERRUPTED;
        }
        try {
            CookResult result = delegate.cookTick(level, maid, pos, node);
            return result == null ? CookResult.INTERRUPTED : result;
        } catch (Throwable throwable) {
            fail("cookTick", throwable);
            return CookResult.INTERRUPTED;
        }
    }

    @Override
    public int getTickInterval() {
        if (health.isQuarantined()) {
            return FALLBACK_TICK_INTERVAL;
        }
        try {
            int interval = delegate.getTickInterval();
            return interval < 1 ? FALLBACK_TICK_INTERVAL : interval;
        } catch (Throwable throwable) {
            fail("getTickInterval", throwable);
            return FALLBACK_TICK_INTERVAL;
        }
    }

    private void fail(String action, Throwable throwable) {
        CompatGuard.rethrowIfFatal(throwable);
        health.failure(action, throwable);
    }

    private static List<Ingredient> sanitizeIngredients(@Nullable List<Ingredient> ingredients) {
        if (ingredients == null || ingredients.isEmpty()) {
            return List.of();
        }
        List<Ingredient> result = new ArrayList<>(ingredients.size());
        for (Ingredient ingredient : ingredients) {
            if (ingredient != null) {
                result.add(ingredient);
            }
        }
        return result;
    }

    private static List<CountedItem> sanitizeInputs(@Nullable List<CountedItem> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        return inputs.stream().filter(Objects::nonNull).toList();
    }
}
