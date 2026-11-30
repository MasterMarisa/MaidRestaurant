package com.mastermarisa.maid_restaurant.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BlockUsageUtil {
    private static final Map<ResourceKey<Level>, Map<Long, UUID>> OCCUPIED = new ConcurrentHashMap<>();

    @Nullable
    private static Map<Long, UUID> existing(Level level) {
        return OCCUPIED.get(level.dimension());
    }

    private static Map<Long, UUID> map(Level level) {
        return OCCUPIED.computeIfAbsent(level.dimension(), key -> new ConcurrentHashMap<>());
    }

    public static void add(Level level, BlockPos pos, UUID uuid) {
        map(level).put(pos.asLong(), uuid);
    }

    public static void remove(Level level, BlockPos pos, UUID uuid) {
        Map<Long, UUID> map = existing(level);
        if (map != null) {
            map.remove(pos.asLong(), uuid);
        }
    }

    public static boolean isUsing(Level level, BlockPos pos, UUID uuid) {
        Map<Long, UUID> map = existing(level);
        return map != null && uuid.equals(map.get(pos.asLong()));
    }

    public static boolean isUsed(Level level, BlockPos pos) {
        Map<Long, UUID> map = existing(level);
        return map != null && map.containsKey(pos.asLong());
    }
}
