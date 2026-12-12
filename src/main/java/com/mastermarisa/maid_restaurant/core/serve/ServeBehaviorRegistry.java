package com.mastermarisa.maid_restaurant.core.serve;

import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class ServeBehaviorRegistry {
    private static final Map<ResourceLocation, IServeBehavior> REGISTRY = new LinkedHashMap<>();
    private static final List<IServeBehavior> ORDERED = new ArrayList<>();

    private ServeBehaviorRegistry() {
    }

    public static void register(IServeBehavior behavior) {
        IServeBehavior previous = REGISTRY.put(behavior.getID(), behavior);
        if (previous != null) {
            ORDERED.remove(previous);
        }
        ORDERED.add(behavior);
        ORDERED.sort(Comparator.comparingInt(IServeBehavior::getPriority));
    }

    @Nullable
    public static IServeBehavior get(ResourceLocation id) {
        return REGISTRY.get(id);
    }

    @Nullable
    public static IServeBehavior find(ServerLevel level, BlockPos pos, ItemStack dish) {
        if (dish.isEmpty()) {
            return null;
        }
        for (IServeBehavior behavior : ORDERED) {
            if (behavior.isValidTarget(level, pos, dish)) {
                return behavior;
            }
        }
        return null;
    }
}
