package com.mastermarisa.maid_restaurant.core.cook;

import com.mastermarisa.maid_restaurant.api.ICookCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.*;


public class CookCapabilityRegistry {
    private static final Map<ResourceLocation, ICookCapability> registry = new LinkedHashMap<>();
    private static final Map<RecipeType<?>, ICookCapability> typeMap = new LinkedHashMap<>();

    public static void register(ICookCapability capability) {
        registry.put(capability.getID(), capability);
        typeMap.put(capability.getRecipeType(), capability);
    }

    @Nullable
    public static ICookCapability get(ResourceLocation id) {
        return registry.getOrDefault(id, null);
    }

    @Nullable
    public static ICookCapability get(RecipeType<?> type) {
        return typeMap.getOrDefault(type, null);
    }

    public static List<RecipeType<?>> getRegisteredTypes() {
        return typeMap.keySet().stream().toList();
    }

    public static Collection<ICookCapability> getAll() {
        return Collections.unmodifiableCollection(registry.values());
    }
}
