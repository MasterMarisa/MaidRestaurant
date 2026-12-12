package com.mastermarisa.maid_restaurant.core.plan;

import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import net.minecraft.world.item.crafting.Recipe;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class NodePlanner {
    private NodePlanner() {}

    public static Resolution resolve(RecipeNode node, PlanInput input) {
        return resolve(node, input, requiredCount(node, input));
    }

    public static Resolution resolve(RecipeNode node, PlanInput input, int required) {
        if (required <= 0) return new Resolution.Satisfied();

        Need need = new Need(node.getIngredient(), required);

        Resolution fromSupply = fetch(need, input.supply());
        if (fromSupply != null) return fromSupply;

        WorldContext world = input.world();
        if (hasRecipe(node, world) && !node.getChildren().isEmpty()) {
            List<Need> children = childNeeds(node, need.amount(), world, input.childrenInPlace());
            return new Resolution.Craft(need, children, isReady(children));
        }

        return new Resolution.Impossible(need,
                node.isLeaf() ? Resolution.Reason.NO_SUPPLY : Resolution.Reason.NO_RECIPE);
    }

    public static int requiredCount(RecipeNode node, PlanInput input) {
        return node.required(input.world(), input.parentCount());
    }

    public static int childDeficit(RecipeNode parent, RecipeNode child, int parentCount,
                                   WorldContext world, List<CountedItem> inPlace) {
        int index = parent.getChildren().indexOf(child);
        if (index < 0) {
            return 0;
        }
        return childNeeds(parent, parentCount, world, inPlace).get(index).amount();
    }

    public static List<Need> childNeeds(RecipeNode node, int parentCount, WorldContext world,
                                        List<CountedItem> inPlace) {
        List<RecipeNode> children = node.getChildren();
        List<Need> needs = new ArrayList<>(children.size());
        if (parentCount <= 0) {
            for (RecipeNode child : children) {
                needs.add(new Need(child.getIngredient(), 0));
            }
            return List.copyOf(needs);
        }

        ICookCapability capability = node.getCapability();
        Recipe<?> recipe = node.getRecipe(world.recipes());
        SupplyLedger ledger = SupplyLedger.of(world, inPlace);
        for (RecipeNode child : children) {
            int wanted = wantedCount(child, parentCount, capability, recipe, world);
            needs.add(new Need(child.getIngredient(), ledger.deficit(child.getIngredient(), wanted)));
        }
        return List.copyOf(needs);
    }

    private static int wantedCount(RecipeNode child, int parentCount,
                                   @Nullable ICookCapability capability, @Nullable Recipe<?> recipe,
                                   WorldContext world) {
        if (capability == null || recipe == null) {
            return 0;
        }
        IngredientStack stack = child.getCachedIngredient();
        if (stack == null) {
            return 0;
        }
        return capability.getIngredientCount(recipe, parentCount, stack, world.recipes().registries());
    }

    private static boolean isReady(List<Need> children) {
        for (Need child : children) {
            if (child.amount() > 0) return false;
        }
        return true;
    }

    @Nullable
    private static Resolution fetch(Need need, @Nullable ISupplySource supply) {
        if (supply == null) return null;

        SupplyTarget target = supply.findFirst(need.ingredient());
        if (target == null) return null;
        return new Resolution.Fetch(need, target);
    }

    private static boolean hasRecipe(RecipeNode node, WorldContext world) {
        return node.getCapability() != null && node.getRecipe(world.recipes()) != null;
    }
}
