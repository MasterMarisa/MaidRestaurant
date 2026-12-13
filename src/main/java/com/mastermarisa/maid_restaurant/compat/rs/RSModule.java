package com.mastermarisa.maid_restaurant.compat.rs;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.rs.storage.RSStorage;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "refinedstorage")
public class RSModule implements ICompatModule {
    @Override
    public void registerStorages() {
        CompatRegistrar.storage("refinedstorage:terminal", RSStorage::new);
    }
}
