package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;

import java.util.Set;

public interface IZoneHolder {
    Set<ZoneSlot> zoneSlots();

    default boolean supportsZone(ZoneSlot slot) {
        return this.zoneSlots().contains(slot);
    }
}
