package com.mastermarisa.maid_restaurant.compat.bakeries;

import com.mastermarisa.maid_restaurant.compat.bakeries.cook.BlenderCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.DoughCraftingTableCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.FermentationBoxCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.FlourSieveCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.OvenCapability;
import net.minecraftforge.fml.ModList;

public class BakeriesCompat {
    public static final boolean LOADED = ModList.get().isLoaded("bakeries");

    public static void registerCapabilities() {
        if (LOADED) {
            DoughCraftingTableCapability.register();
            FlourSieveCapability.register();
            BlenderCapability.register();
            FermentationBoxCapability.register();
            OvenCapability.register();
        }
    }
}
