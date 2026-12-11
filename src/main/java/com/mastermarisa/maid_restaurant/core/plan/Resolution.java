package com.mastermarisa.maid_restaurant.core.plan;

import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

public sealed interface Resolution {
    record Satisfied() implements Resolution {}

    record Fetch(Need need, SupplyTarget target) implements Resolution {}

    record FetchEntry(RecipeNode node, Ingredient ingredient, int amount, int required) {}

    record FetchBatch(List<FetchEntry> entries, SupplyTarget target) implements Resolution {}

    record Craft(Need need, List<Need> children, boolean ready) implements Resolution {}

    record Impossible(Need need, Reason reason) implements Resolution {}

    enum Reason {
        NO_SUPPLY,
        NO_RECIPE
    }
}
