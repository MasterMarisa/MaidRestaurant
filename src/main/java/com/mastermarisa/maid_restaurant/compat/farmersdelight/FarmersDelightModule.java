package com.mastermarisa.maid_restaurant.compat.farmersdelight;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.cook.CookingPotCapability;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.cook.CuttingBoardCapability;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "farmersdelight")
public class FarmersDelightModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CompatRegistrar.cook("farmersdelight:cooking_pot", CookingPotCapability::new);
        CompatRegistrar.cook("farmersdelight:cutting_board", CuttingBoardCapability::new);
    }
}
