package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.FruitBasketBlockEntity;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

public class FruitBasketStorage implements IMaidStorage {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "fruit_basket");

    public static void register() {
        MaidStorageRegistry.register(new FruitBasketStorage());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public boolean isValid(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FruitBasketBlockEntity;
    }

    @Override
    public Extraction beginExtract(Level level, BlockPos pos, Ingredient ingredient, int amount) {
        if (level.getBlockEntity(pos) instanceof FruitBasketBlockEntity be) {
            List<ItemStack> result = InvUtil.extractPartial(be.getItems(), amount, ingredient, false);
            if (result.isEmpty()) {
                return Extraction.failed();
            }
            be.refresh();
            return Extraction.completed(result);
        }
        return Extraction.failed();
    }

    @Override
    public ItemStack insert(Level level, BlockPos pos, ItemStack stack, boolean simulate) {
        if (level.getBlockEntity(pos) instanceof FruitBasketBlockEntity be) {
            if (stack.getItem().canFitInsideContainerItems()) {
                ItemStack result = ItemHandlerHelper.insertItemStacked(be.getItems(), stack, simulate);
                if (!simulate) be.refresh();
                return result;
            }
        }
        return stack;
    }

    @Override
    public int count(Level level, BlockPos pos, Ingredient ingredient) {
        if (level.getBlockEntity(pos) instanceof FruitBasketBlockEntity be) {
            return InvUtil.count(be.getItems(), ingredient);
        }
        return 0;
    }
}
