package com.mastermarisa.maid_restaurant.api;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public interface ISpecialOrder {
    boolean process(ServerLevel level, RestaurantKey restaurant, ItemStack order);
}
