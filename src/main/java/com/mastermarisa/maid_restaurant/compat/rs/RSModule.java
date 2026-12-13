package com.mastermarisa.maid_restaurant.compat.rs;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.rs.storage.RSStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;

@RestaurantExtension(mods = "refinedstorage")
public class RSModule implements ICompatModule {
    @Override
    public void registerStorages() {
        MaidStorageRegistry.register(new RSStorage());
    }
}
