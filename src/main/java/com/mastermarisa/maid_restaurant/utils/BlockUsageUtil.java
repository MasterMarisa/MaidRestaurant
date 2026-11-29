package com.mastermarisa.maid_restaurant.utils;

import net.minecraft.core.BlockPos;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BlockUsageUtil {
    private static final ConcurrentHashMap<Long, UUID> OCCUPIED = new ConcurrentHashMap<>();

    public static void add(BlockPos pos, UUID uuid) {
        OCCUPIED.put(pos.asLong(), uuid);
    }

    public static void remove(BlockPos pos, UUID uuid) {
        OCCUPIED.remove(pos.asLong(), uuid);
    }

    public static boolean isUsing(BlockPos pos, UUID uuid) {
        return uuid.equals(OCCUPIED.get(pos.asLong()));
    }

    public static boolean isUsed(BlockPos pos) {
        return OCCUPIED.containsKey(pos.asLong());
    }
}
