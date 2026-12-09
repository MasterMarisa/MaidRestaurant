package com.mastermarisa.maid_restaurant.api;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;

public interface IMaidStorage {
    ResourceLocation getID();

    default int getPriority() { return 5; }

    boolean isValid(Level level, BlockPos pos);

    List<ItemStack> extract(Level level, BlockPos pos, Ingredient ingredient, int amount, boolean simulate);

    ItemStack insert(Level level, BlockPos pos, ItemStack stack, boolean simulate);

    int count(Level level, BlockPos pos, Ingredient ingredient);

    default Extraction beginExtract(Level level, BlockPos pos, Ingredient ingredient, int amount) {
        List<ItemStack> items = extract(level, pos, ingredient, amount, false);
        return items.isEmpty() ? Extraction.failed() : Extraction.completed(items);
    }

    interface Extraction {
        enum Status { RUNNING, DONE, FAILED }

        Status tick(Level level, EntityMaid maid);

        List<ItemStack> result();

        default BlockPos pickupPos() { return null; }

        default void cancel(Level level) {}

        static Extraction completed(List<ItemStack> items) {
            List<ItemStack> result = items.stream().map(ItemStack::copy).toList();
            return new Extraction() {
                @Override
                public Status tick(Level level, EntityMaid maid) {
                    return Status.DONE;
                }

                @Override
                public List<ItemStack> result() {
                    return result;
                }
            };
        }

        static Extraction failed() {
            return new Extraction() {
                @Override
                public Status tick(Level level, EntityMaid maid) {
                    return Status.FAILED;
                }

                @Override
                public List<ItemStack> result() {
                    return List.of();
                }
            };
        }
    }
}
