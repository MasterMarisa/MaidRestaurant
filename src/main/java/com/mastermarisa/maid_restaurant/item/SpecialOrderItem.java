package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.api.ISpecialOrder;
import net.minecraft.world.item.Item;

public abstract class SpecialOrderItem extends Item {
    public SpecialOrderItem(Properties properties) {
        super(properties);
    }

    public abstract ISpecialOrder getProcessor();
}
