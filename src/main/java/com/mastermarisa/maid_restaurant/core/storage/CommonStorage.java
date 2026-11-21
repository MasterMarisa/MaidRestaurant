package com.mastermarisa.maid_restaurant.core.storage;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.uitls.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CommonStorage implements IMaidStorage {
    public static final ResourceLocation ID = MaidRestaurant.modLoc("common");

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return Items.CHEST.getDefaultInstance(); }

    @Override
    public boolean isValid(Level level, BlockPos pos) {
        return getItemHandler(level,pos) != null;
    }

    @Override
    public List<ItemStack> extract(Level level, BlockPos pos, Ingredient ingredient, int amount, boolean simulate) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = getItemHandler(level,pos);
        if (blockEntity != null && handler != null) {
            List<ItemStack> extracted = InvUtil.extractPartial(handler, amount, ingredient, simulate);
            if (!simulate) {
                blockEntity.setChanged();
            }
            return extracted;
        }
        return List.of();
    }

    @Override
    public ItemStack insert(Level level, BlockPos pos, ItemStack stack, boolean simulate) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = getItemHandler(level,pos);
        if (blockEntity != null && handler != null) {
            ItemStack leftover = ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
            if (!simulate) {
                blockEntity.setChanged();
            }
            return leftover;
        }
        return stack;
    }

    @Override
    public int count(Level level, BlockPos pos, Ingredient ingredient) {
        IItemHandler handler = getItemHandler(level, pos);
        if (handler == null) return 0;
        return InvUtil.count(handler, ingredient);
    }

    @Nullable
    private IItemHandler getItemHandler(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            // 1.21.1 caps are looked up through the level/block entity instead of LazyOptional
            return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, blockEntity.getBlockState(), blockEntity, null);
        }
        return null;
    }
}
