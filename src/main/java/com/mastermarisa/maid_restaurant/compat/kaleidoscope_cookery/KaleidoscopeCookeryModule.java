package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.*;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve.CandiedSkewerServeBehavior;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve.TeacupServeBehavior;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage.FruitBasketStorage;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage.TableStorage;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;

@RestaurantExtension(mods = "kaleidoscope_cookery")
public class KaleidoscopeCookeryModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CookCapabilityRegistry.register(new PotCapability());
        CookCapabilityRegistry.register(new StockpotCapability());
        CookCapabilityRegistry.register(new SteamerCapability());
        CookCapabilityRegistry.register(new TeapotCapability());
        CookCapabilityRegistry.register(new ChoppingBoardCapability());
    }

    @Override
    public void registerStorages() {
        MaidStorageRegistry.register(new TableStorage());
        MaidStorageRegistry.register(new FruitBasketStorage());
    }

    @Override
    public void registerServeBehaviors() {
        ServeBehaviorRegistry.register(new TeacupServeBehavior());
        ServeBehaviorRegistry.register(new CandiedSkewerServeBehavior());
    }
}
