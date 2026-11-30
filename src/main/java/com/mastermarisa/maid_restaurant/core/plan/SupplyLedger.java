package com.mastermarisa.maid_restaurant.core.plan;

import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

public final class SupplyLedger {
    private final List<CountedItem> pool;
    private final int[] remaining;

    private SupplyLedger(List<CountedItem> pool) {
        this.pool = pool;
        this.remaining = new int[pool.size()];
        for (int i = 0; i < pool.size(); i++) {
            this.remaining[i] = pool.get(i).count();
        }
    }

    public static SupplyLedger of(WorldContext world, List<CountedItem> inPlace) {
        List<CountedItem> inventory = world.items().contents();
        if (inPlace.isEmpty()) {
            return new SupplyLedger(inventory);
        }
        List<CountedItem> pool = new ArrayList<>(inPlace.size() + inventory.size());
        pool.addAll(inPlace);
        pool.addAll(inventory);
        return new SupplyLedger(pool);
    }

    public int claim(Ingredient ingredient, int want) {
        if (want <= 0 || ingredient.isEmpty()) {
            return 0;
        }
        int claimed = 0;
        for (int i = 0; i < this.pool.size() && claimed < want; i++) {
            int available = this.remaining[i];
            if (available <= 0 || !this.pool.get(i).matches(ingredient)) {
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
