package com.mastermarisa.maid_restaurant.core.plan;

import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

public final class SupplyLedger {
    private final List<ItemStack> pool;
    private final int[] remaining;

    private SupplyLedger(List<ItemStack> pool) {
        this.pool = pool;
        this.remaining = new int[pool.size()];
        for (int i = 0; i < pool.size(); i++) {
            this.remaining[i] = pool.get(i).getCount();
        }
    }

    public static SupplyLedger of(WorldContext world, List<ItemStack> inPlace) {
        List<ItemStack> pool = new ArrayList<>(inPlace.size() + 16);
        for (ItemStack stack : inPlace) {
            if (!stack.isEmpty()) {
                pool.add(stack);
            }
        }
        for (ItemStack stack : world.items().stacks()) {
            if (!stack.isEmpty()) {
                pool.add(stack);
            }
        }
        return new SupplyLedger(pool);
    }

    public int claim(Ingredient ingredient, int want) {
        if (want <= 0 || ingredient.isEmpty()) {
            return 0;
        }
        int claimed = 0;
        for (int i = 0; i < this.pool.size() && claimed < want; i++) {
            int available = this.remaining[i];
            if (available <= 0) {
                continue;
            }
            if (!ingredient.test(this.pool.get(i))) {
                continue;
            }
            int take = Math.min(want - claimed, available);
            this.remaining[i] = available - take;
            claimed += take;
        }
        return claimed;
    }

    public int deficit(Ingredient ingredient, int want) {
        return Math.max(0, want - claim(ingredient, want));
    }
}
