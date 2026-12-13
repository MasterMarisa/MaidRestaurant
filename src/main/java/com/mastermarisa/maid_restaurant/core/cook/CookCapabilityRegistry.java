package com.mastermarisa.maid_restaurant.core.cook;

import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.guard.GuardedCookCapability;
import com.mastermarisa.maid_restaurant.guard.GuardedEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.*;


public class CookCapabilityRegistry {
    private static final Map<ResourceLocation, ICookCapability> registry = new LinkedHashMap<>();
    private static final Map<RecipeType<?>, ICookCapability> typeMap = new LinkedHashMap<>();

    public static void register(ICookCapability capability) {
        tryRegister(capability);
    }

    public static boolean tryRegister(ICookCapability capability) {
        ICookCapability guarded = GuardedCookCapability.wrap(capability);
        if (guarded == null) {
            return false;
        }

        ResourceLocation id = guarded.getID();
        ICookCapability previous = registry.put(id, guarded);
        if (previous != null && previous != guarded) {
            typeMap.values().removeIf(value -> value == previous);
        }

        typeMap.put(guarded.getRecipeType(), guarded);
        return true;
    }

    @Nullable
    public static ICookCapability get(ResourceLocation id) {
        ICookCapability capability = registry.get(id);
        return isActive(capability) ? capability : null;
    }

    @Nullable
    public static ICookCapability get(RecipeType<?> type) {
        ICookCapability capability = typeMap.get(type);
        return isActive(capability) ? capability : null;
    }

    public static List<RecipeType<?>> getRegisteredTypes() {
        List<RecipeType<?>> types = new ArrayList<>(typeMap.size());
        for (Map.Entry<RecipeType<?>, ICookCapability> entry : typeMap.entrySet()) {
            if (isActive(entry.getValue())) {
                types.add(entry.getKey());
            }
        }
        return types;
    }

    public static Collection<ICookCapability> getAll() {
        List<ICookCapability> active = new ArrayList<>(registry.size());
        for (ICookCapability capability : registry.values()) {
            if (isActive(capability)) {
                active.add(capability);
            }
        }
        return Collections.unmodifiableList(active);
    }

    public static boolean isActive(@Nullable ICookCapability capability) {
        if (capability == null) {
            return false;
        }
        return !(capability instanceof GuardedEntry guarded) || !guarded.isQuarantined();
    }
}
