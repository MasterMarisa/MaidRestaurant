package com.mastermarisa.maid_restaurant.compat.aeronautics;

import net.neoforged.fml.ModList;

public final class AeronauticsCompat {
    public static final boolean LOADED = ModList.get().isLoaded("aeronautics") && ModList.get().isLoaded("sable");

    private AeronauticsCompat() {
    }

    public static void bootstrap() {
        if (!LOADED) {
            return;
        }
        SableSpaceContext.install();
    }
}
