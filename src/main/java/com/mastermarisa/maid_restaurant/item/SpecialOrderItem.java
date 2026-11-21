package com.mastermarisa.maid_restaurant.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public abstract class SpecialOrderItem extends Item {
    public SpecialOrderItem(Properties properties) {
        super(properties);
    }

    public abstract ResourceLocation getOrderType();
}
