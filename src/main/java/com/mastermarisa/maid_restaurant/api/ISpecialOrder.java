package com.mastermarisa.maid_restaurant.api;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public interface ISpecialOrder {
    ResourceLocation getID();

    boolean process(ServerLevel level, RestaurantKey restaurant, ItemStack order);
}
