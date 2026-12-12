package com.mastermarisa.maid_restaurant.data.zone;

import org.jetbrains.annotations.Nullable;
import java.util.Locale;

public enum ZoneSlot {
    WORK("gui.maid_restaurant.zone.work"),
    STORAGE("gui.maid_restaurant.zone.storage"),
    PREP("gui.maid_restaurant.zone.prep"),
    AREA("gui.maid_restaurant.area");

    private final String key;
    private final String labelKey;

    ZoneSlot(String labelKey) {
        this.key = this.name().toLowerCase(Locale.ROOT);
        this.labelKey = labelKey;
    }

    public String key() {
        return this.key;
    }

    public String labelKey() {
        return this.labelKey;
    }

    @Nullable
    public static ZoneSlot fromKey(String key) {
        for (ZoneSlot slot : values()) {
            if (slot.key.equals(key)) {
                return slot;
            }
        }
        return null;
    }
}
