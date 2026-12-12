package com.mastermarisa.maid_restaurant.data.zone;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

public final class ZoneSummary {
    private ZoneSummary() {
    }

    public static Component shortSummary(@Nullable AbstractZone zone) {
        if (zone == null) {
            return Component.translatable("gui.maid_restaurant.zone.none");
        }
        if (zone instanceof CuboidZone cuboid) {
            return Component.translatable("gui.maid_restaurant.zone.cuboid_summary",
                    cuboid.getMax().getX() - cuboid.getMin().getX() + 1,
                    cuboid.getMax().getY() - cuboid.getMin().getY() + 1,
                    cuboid.getMax().getZ() - cuboid.getMin().getZ() + 1);
        }
        return Component.translatable("gui.maid_restaurant.zone.pointset_summary", zone.size());
    }

    public static Component fullSummary(@Nullable AbstractZone zone) {
        if (zone == null) {
            return shortSummary(null);
        }
        return Component.translatable("gui.maid_restaurant.zone.full_summary", shortSummary(zone), zone.size());
    }
}
