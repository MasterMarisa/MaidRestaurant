package com.mastermarisa.maid_restaurant.core.plan;

import net.minecraft.world.item.crafting.Ingredient;

import org.jetbrains.annotations.Nullable;
import java.util.List;

public interface ISupplySource {
    List<SupplyTarget> find(Ingredient ingredient, int want);

    @Nullable
    default SupplyTarget findFirst(Ingredient ingredient) {
        List<SupplyTarget> targets = find(ingredient, Integer.MAX_VALUE);
        return targets.isEmpty() ? null : targets.getFirst();
    }
}
