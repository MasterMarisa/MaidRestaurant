package com.mastermarisa.maid_restaurant.api;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public interface IServeBehavior {
    ResourceLocation getID();

    default int getPriority() { return 5; }

    boolean isValidTarget(ServerLevel level, BlockPos pos, ItemStack dish);

    int serve(ServerLevel level, EntityMaid maid, BlockPos pos, Ingredient dish, int amount);
}
