package com.mastermarisa.maid_restaurant.data.zone;

public enum ZoneSpace {
    WORLD("world"),
    PLOT("plot");

    public static final String TAG_SPACE = "space";

    private final String tagName;

    ZoneSpace(String tagName) {
        this.tagName = tagName;
    }

    public String tagName() {
        return this.tagName;
    }

    public static ZoneSpace fromTagName(String name) {
        for (ZoneSpace space : values()) {
            if (space.tagName.equalsIgnoreCase(name)) {
                return space;
            }
        }
        return WORLD;
    }
}
