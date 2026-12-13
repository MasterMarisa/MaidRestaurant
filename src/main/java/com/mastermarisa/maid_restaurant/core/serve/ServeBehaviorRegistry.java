package com.mastermarisa.maid_restaurant.core.serve;

import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.guard.GuardedEntry;
import com.mastermarisa.maid_restaurant.guard.GuardedServeBehavior;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ServeBehaviorRegistry {
    private static final Map<ResourceLocation, IServeBehavior> REGISTRY = new LinkedHashMap<>();
    private static final List<IServeBehavior> ORDERED = new ArrayList<>();

    private ServeBehaviorRegistry() {
    }

    public static void register(IServeBehavior behavior) {
        tryRegister(behavior);
    }

    public static boolean tryRegister(IServeBehavior behavior) {
        IServeBehavior guarded = GuardedServeBehavior.wrap(behavior);
        if (guarded == null) {
            return false;
        }

        IServeBehavior previous = REGISTRY.put(guarded.getID(), guarded);
        if (previous != null && previous != guarded) {
            ORDERED.remove(previous);
        }
        ORDERED.add(guarded);
        ORDERED.sort(Comparator.comparingInt(IServeBehavior::getPriority));
        return true;
    }

    @Nullable
    public static IServeBehavior get(ResourceLocation id) {
        IServeBehavior behavior = REGISTRY.get(id);
        return isActive(behavior) ? behavior : null;
    }

    @Nullable
    public static IServeBehavior find(ServerLevel level, BlockPos pos, ItemStack dish) {
        if (dish.isEmpty()) {
            return null;
        }
        for (IServeBehavior behavior : ORDERED) {
            if (behavior instanceof GuardedEntry guarded && guarded.isQuarantined()) {
                continue;
            }
            if (behavior.isValidTarget(level, pos, dish)) {
                return behavior;
            }
        }
        return null;
    }

    private static boolean isActive(@Nullable IServeBehavior behavior) {
        if (behavior == null) {
            return false;
        }
        return !(behavior instanceof GuardedEntry guarded) || !guarded.isQuarantined();
    }
}
