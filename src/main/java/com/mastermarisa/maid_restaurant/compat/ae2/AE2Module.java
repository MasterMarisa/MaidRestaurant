package com.mastermarisa.maid_restaurant.compat.ae2;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.ae2.storage.AE2Storage;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "ae2")
public class AE2Module implements ICompatModule {
    @Override
    public void registerStorages() {
        CompatRegistrar.storage("ae2:terminal", AE2Storage::new);
    }
}
