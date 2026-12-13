package com.mastermarisa.maid_restaurant.compat.bakeries;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.BlenderCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.DoughCraftingTableCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.FermentationBoxCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.FlourSieveCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.OvenCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;

@RestaurantExtension(mods = "bakeries")
public class BakeriesModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CookCapabilityRegistry.register(new DoughCraftingTableCapability());
        CookCapabilityRegistry.register(new FlourSieveCapability());
        CookCapabilityRegistry.register(new BlenderCapability());
        CookCapabilityRegistry.register(new FermentationBoxCapability());
        CookCapabilityRegistry.register(new OvenCapability());
    }
}
