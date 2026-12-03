package com.mastermarisa.maid_restaurant.core.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

public final class MaidWorldView implements IWorldView {
    private final IItemHandler maidInv;

    private MaidWorldView(IItemHandler maidInv) {
        this.maidInv = maidInv;
    }

    public static MaidWorldView of(EntityMaid maid) {
        return new MaidWorldView(maid.getAvailableInv(false));
    }

    public static MaidWorldView of(IItemHandler maidInv) {
        return new MaidWorldView(maidInv);
    }

    @Override
    public int held(Ingredient ingredient) {
        return InvUtil.count(maidInv, ingredient);
    }

    @Override
    public List<CountedItem> contents() {
        List<CountedItem> items = new ArrayList<>(maidInv.getSlots());
        for (int i = 0; i < maidInv.getSlots(); i++) {
            ItemStack stack = maidInv.getStackInSlot(i);
            if (!stack.isEmpty()) {
                items.add(CountedItem.of(stack));
            }
        }
        return items;
    }
}
