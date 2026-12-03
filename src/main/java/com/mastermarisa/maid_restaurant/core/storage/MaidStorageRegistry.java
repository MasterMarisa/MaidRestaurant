package com.mastermarisa.maid_restaurant.core.storage;

import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MaidStorageRegistry {
    private static final Map<ResourceLocation, IMaidStorage> registry = new LinkedHashMap<>();
    private static final List<IMaidStorage> ordered = new ArrayList<>();

    public static void register(IMaidStorage storage) {
        registry.put(storage.getID(), storage);
        ordered.add(storage);
        ordered.sort(Comparator.comparingInt(IMaidStorage::getPriority));
    }

    @Nullable
    public static IMaidStorage tryGetAt(Level level, BlockPos pos) {
        for (IMaidStorage storage : ordered) {
            if (storage.isValid(level, pos)) {
                return storage;
            }
        }
        return null;
    }
}
