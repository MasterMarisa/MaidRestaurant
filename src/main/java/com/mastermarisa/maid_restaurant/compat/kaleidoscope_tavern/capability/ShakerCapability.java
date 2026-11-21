package com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.capability;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopetavern.item.ShakerItem;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ShakerCapability implements ICookCapability {
    public static final ResourceLocation ID = KaleidoscopeTavern.modLoc("shaker");
    private static final Supplier<Ingredient> EMPTY_GLASSWARE = Suppliers.memoize(() -> Ingredient.of(ModItems.EMPTY_GLASSWARE.get()));
    private static final Supplier<Ingredient> SHAKER = Suppliers.memoize(() -> Ingredient.of(ModItems.SHAKER.get()));

    public static void register() {
        CapabilityRegistry.register(new ShakerCapability());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return ModItems.SHAKER.get().getDefaultInstance(); }

    @Override
    public RecipeType<?> getRecipeType() { return ModRecipes.SHAKER_RECIPE; }

    @Override
    public List<Ingredient> getRequiredIngredients(Recipe<?> recipe) {
        List<Ingredient> ingredients = new ArrayList<>(ICookCapability.super.getRequiredIngredients(recipe));
        ingredients.add(EMPTY_GLASSWARE.get());
        ingredients.add(SHAKER.get());
        return ingredients;
    }

    @Override
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, RegistryAccess registries) {
        if (IngredientUtil.equals(SHAKER.get(), stack.getIngredient())) {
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

        if (!maid.getMainHandItem().is(ModItems.SHAKER.get())) {
            int index = InvUtil.findSlot(maidInv, SHAKER.get());
            if (index == -1) {
                return CookResult.INTERRUPTED;
            }
            InvUtil.exchangeToHand(maid, InteractionHand.MAIN_HAND, index);
        }
        maid.stopUsingItem();

        ShakerRecipe recipe = (ShakerRecipe) node.getRecipe(LevelRecipeLookup.of(level));
        if (recipe == null) {
            return CookResult.INTERRUPTED;
        }

        ItemStack result = recipe.getResultItem(level.registryAccess());
        ItemStack itemInHand = maid.getMainHandItem();
        if (ShakerItem.hasResult(itemInHand)) {
            if (InvUtil.extractFull(maidInv, 1, EMPTY_GLASSWARE.get(), false).isEmpty()) {
                return CookResult.INTERRUPTED;
            }
            InvUtil.getItemToMaid(maid, ShakerItem.getResult(itemInHand));
            ShakerItem.removeAll(itemInHand);
            if (node.calculateCount(new WorldContext(MaidWorldView.of(maid), LevelRecipeLookup.of(level))) <= 0) {
                return CookResult.DONE;
            }
        }

        for (var ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            if (InvUtil.extractFull(maidInv, 1, ingredient, true).isEmpty()) {
                return CookResult.INTERRUPTED;
            }
        }

        int index = 0;
        ItemStackHandler items;
        if (ShakerItem.hasStorage(itemInHand)) {
            items = ShakerItem.getStorage(itemInHand);
        } else {
            items = new ItemStackHandler(3);
        }

        for (var ingredient : recipe.getIngredients()) {
            if (index >= 3 || ingredient.isEmpty()) continue;
            ItemStack stack = InvUtil.extractFull(maidInv, 1, ingredient, false).getFirst();
            items.setStackInSlot(index++, stack);
        }
        ShakerItem.setStorage(itemInHand, items);
        ShakerItem.setResult(itemInHand, result.copy());
        maid.startUsingItem(InteractionHand.MAIN_HAND);

        return CookResult.PROGRESS;
    }

    @Override
    public int getTickInterval() {
        return 95;
    }
}
