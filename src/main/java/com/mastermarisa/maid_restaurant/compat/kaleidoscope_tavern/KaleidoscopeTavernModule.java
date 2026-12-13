package com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.cook.ShakerCapability;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "kaleidoscope_tavern")
public class KaleidoscopeTavernModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CompatRegistrar.cook("kaleidoscope_tavern:shaker", ShakerCapability::new);
    }
}
