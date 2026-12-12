package com.mastermarisa.maid_restaurant.compat.sable;

import net.neoforged.fml.ModList;

public final class SableCompat {
    public static final boolean LOADED = ModList.get().isLoaded("sable");

    private SableCompat() {
    }

    public static void bootstrap() {
        if (!LOADED) {
            return;
        }
        SableSpaceContext.install();
    }
}
