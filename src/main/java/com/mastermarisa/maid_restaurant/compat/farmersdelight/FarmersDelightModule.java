package com.mastermarisa.maid_restaurant.compat.farmersdelight;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.cook.CookingPotCapability;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.cook.CuttingBoardCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;

@RestaurantExtension(mods = "farmersdelight")
public class FarmersDelightModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CookCapabilityRegistry.register(new CookingPotCapability());
        CookCapabilityRegistry.register(new CuttingBoardCapability());
    }
}
