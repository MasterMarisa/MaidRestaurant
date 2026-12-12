package com.mastermarisa.maid_restaurant.core.ship;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSpace;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;

public final class SpaceFeedback {
    private SpaceFeedback() {
    }

    public static boolean zoneUnavailable(EntityMaid maid, @Nullable AbstractZone zone) {
        if (zone == null || zone.getZoneSpace() != ZoneSpace.PLOT) {
            return false;
        }
        Iterator<BlockPos> iterator = zone.iterator();
        if (!iterator.hasNext()) {
            return false;
        }
        return !SpaceSupport.of(maid).accepts(iterator.next(), ZoneSpace.PLOT);
    }
}
