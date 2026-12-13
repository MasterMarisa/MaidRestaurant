package com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.cook.ShakerCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;

@RestaurantExtension(mods = "kaleidoscope_tavern")
public class KaleidoscopeTavernModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CookCapabilityRegistry.register(new ShakerCapability());
    }
}
