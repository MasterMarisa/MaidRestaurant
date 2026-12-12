package com.mastermarisa.maid_restaurant.compat.bakeries.cook;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.base.Suppliers;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.api.CookResult;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.utils.IngredientUtil;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.renyigesai.bakeries.common.init.BakeriesItems;
import com.renyigesai.bakeries.common.recipe.FlourSieveRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class FlourSieveCapability implements ICookCapability {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("bakeries", "flour_sieve");
    private static final Supplier<Ingredient> FLOUR_SIEVE = Suppliers.memoize(() -> Ingredient.of(BakeriesItems.FLOUR_SIEVE.get()));

    public static void register() {
        CookCapabilityRegistry.register(new FlourSieveCapability());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return BakeriesItems.FLOUR_SIEVE.get().getDefaultInstance(); }

    @Override
    public RecipeType<?> getRecipeType() { return FlourSieveRecipe.Type.INSTANCE; }

    @Override
    public List<Ingredient> getRequiredIngredients(Recipe<?> recipe) {
        List<Ingredient> ingredients = new ArrayList<>(ICookCapability.super.getRequiredIngredients(recipe));
        ingredients.add(FLOUR_SIEVE.get());
        return ingredients;
    }

    @Override
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, HolderLookup.Provider registries) {
        if (IngredientUtil.equals(FLOUR_SIEVE.get(), stack.getIngredient())) {
            return 1;
        }
        return ICookCapability.super.getIngredientCount(recipe, output, stack, registries);
    }

    @Override
    public List<CountedItem> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
        return List.of();
    }

    @Override
    public @Nullable BlockPos searchWorkBlock(ServerLevel level, AbstractZone zone, EntityMaid maid) {
        return maid.blockPosition().above();
    }

    @Override
    public boolean isValidWorkBlock(ServerLevel level, BlockPos pos) {
        return true;
    }

    @Override
    public CookResult cookTick(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        IItemHandler maidInv = maid.getAvailableInv(false);

        if (!maid.getMainHandItem().is(BakeriesItems.FLOUR_SIEVE.get())) {
            int index = InvUtil.findSlot(maidInv, FLOUR_SIEVE.get());
            if (index == -1) {
                return CookResult.INTERRUPTED;
            }
            InvUtil.exchangeToHand(maid, InteractionHand.MAIN_HAND, index);
        }
        maid.stopUsingItem();

        FlourSieveRecipe recipe = (FlourSieveRecipe) node.getRecipe(LevelRecipeLookup.of(level));
        if (recipe == null) {
            return CookResult.INTERRUPTED;
        }

        WorldContext world = WorldContext.of(maid, level);
        if (node.isFinished(world)) {
            return CookResult.DONE;
        }

        List<Ingredient> ingredients = recipe.getIngredients();
        if (ingredients.isEmpty() || ingredients.getFirst().isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        if (InvUtil.extractFull(maidInv, 1, ingredients.getFirst(), false).isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        ItemStack result = recipe.getResultItem(level.registryAccess());
        InvUtil.getItemToMaid(maid, result.copy());

        ItemStack sieve = maid.getMainHandItem();
        sieve.hurtAndBreak(1, maid, EquipmentSlot.MAINHAND);

        if (node.isFinished(world)) {
            return CookResult.DONE;
        }

        maid.startUsingItem(InteractionHand.MAIN_HAND);
        return CookResult.PROGRESS;
    }

    @Override
    public int getTickInterval() {
        return 16;
    }
}
