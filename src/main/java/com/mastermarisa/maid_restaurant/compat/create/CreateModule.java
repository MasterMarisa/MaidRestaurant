package com.mastermarisa.maid_restaurant.compat.create;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.create.storage.StockTickerStorage;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "create")
public class CreateModule implements ICompatModule {
    @Override
    public void registerStorages() {
        CompatRegistrar.storage("create:stock_ticker", StockTickerStorage::new);
    }
}
