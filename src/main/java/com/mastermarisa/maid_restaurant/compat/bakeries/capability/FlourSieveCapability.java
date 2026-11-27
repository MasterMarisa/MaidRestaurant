package com.mastermarisa.maid_restaurant.compat.bakeries.capability;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.base.Suppliers;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.capability.CookResult;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.MaidWorldView;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.uitls.IngredientUtil;
import com.mastermarisa.maid_restaurant.uitls.InvUtil;
import com.renyigesai.bakeries.init.BakeriesItems;
import com.renyigesai.bakeries.recipe.flour_sieve.FlourSieveRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class FlourSieveCapability implements ICookCapability {
    public static final ResourceLocation ID = new ResourceLocation("bakeries", "flour_sieve");
    private static final Supplier<Ingredient> FLOUR_SIEVE = Suppliers.memoize(() -> Ingredient.of(BakeriesItems.FLOUR_SIEVE.get()));

    public static void register() {
        CapabilityRegistry.register(new FlourSieveCapability());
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
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, RegistryAccess registries) {
        if (IngredientUtil.equals(FLOUR_SIEVE.get(), stack.getIngredient())) {
            return 1;
        }
        return ICookCapability.super.getIngredientCount(recipe, output, stack, registries);
    }

    @Override
    public List<ItemStack> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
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

        WorldContext world = new WorldContext(MaidWorldView.of(maid), LevelRecipeLookup.of(level));
        if (node.calculateCount(world) <= 0) {
            return CookResult.DONE;
        }

        List<Ingredient> ingredients = recipe.getIngredients();
        if (ingredients.isEmpty() || ingredients.get(0).isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        if (InvUtil.extractFull(maidInv, 1, ingredients.get(0), false).isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        ItemStack result = recipe.getResultItem(level.registryAccess());
        InvUtil.getItemToMaid(maid, result.copy());

        ItemStack sieve = maid.getMainHandItem();
        sieve.hurtAndBreak(1, maid, entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));

        if (node.calculateCount(world) <= 0) {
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
