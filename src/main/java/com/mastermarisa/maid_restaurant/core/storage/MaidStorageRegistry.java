package com.mastermarisa.maid_restaurant.core.storage;

import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.guard.GuardedEntry;
import com.mastermarisa.maid_restaurant.guard.GuardedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class MaidStorageRegistry {
    private static final Map<ResourceLocation, IMaidStorage> registry = new LinkedHashMap<>();
    private static final List<IMaidStorage> ordered = new ArrayList<>();

    public static void register(IMaidStorage storage) {
        tryRegister(storage);
    }

    public static boolean tryRegister(IMaidStorage storage) {
        IMaidStorage guarded = GuardedStorage.wrap(storage);
        if (guarded == null) {
            return false;
        }

        IMaidStorage previous = registry.put(guarded.getID(), guarded);
        if (previous != null && previous != guarded) {
            ordered.remove(previous);
        }
        ordered.add(guarded);
        ordered.sort(Comparator.comparingInt(IMaidStorage::getPriority));
        return true;
    }

    @Nullable
    public static IMaidStorage tryGetAt(Level level, BlockPos pos) {
        for (IMaidStorage storage : ordered) {
            if (storage instanceof GuardedEntry guarded && guarded.isQuarantined()) {
                continue;
            }
            if (storage.isValid(level, pos)) {
                return storage;
            }
        }
        return null;
    }
}
