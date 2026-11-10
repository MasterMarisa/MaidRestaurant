package com.mastermarisa.maid_restaurant.core.order;

import com.mastermarisa.maid_restaurant.api.ISpecialOrder;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class SpecialOrderRegistry {
    private static final Map<ResourceLocation, ISpecialOrder> registry = new LinkedHashMap<>();

    public static void register(ISpecialOrder order) {
        registry.put(order.getID(), order);
    }

    @Nullable
    public static ISpecialOrder get(ResourceLocation id) {
        return registry.getOrDefault(id, null);
    }

    public static Collection<ISpecialOrder> getAll() {
        return Collections.unmodifiableCollection(registry.values());
    }

    public static void clear() {
        registry.clear();
    }
}
