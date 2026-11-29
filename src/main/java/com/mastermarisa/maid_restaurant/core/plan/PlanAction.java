package com.mastermarisa.maid_restaurant.core.plan;

import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;

public record PlanAction(RecipeNode node, Resolution resolution) {
}
