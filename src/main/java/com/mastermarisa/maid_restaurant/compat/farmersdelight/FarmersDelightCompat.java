package com.mastermarisa.maid_restaurant.compat.farmersdelight;

import com.mastermarisa.maid_restaurant.compat.farmersdelight.cook.CookingPotCapability;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.cook.CuttingBoardCapability;
import net.minecraftforge.fml.ModList;

public class FarmersDelightCompat {
    public static final boolean LOADED = ModList.get().isLoaded("farmersdelight");

    public static void registerCapabilities() {
        if (LOADED) {
            CookingPotCapability.register();
            CuttingBoardCapability.register();
        }
    }
}
