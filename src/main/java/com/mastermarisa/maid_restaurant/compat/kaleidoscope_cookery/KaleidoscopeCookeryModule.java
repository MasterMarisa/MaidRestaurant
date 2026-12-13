package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.ChoppingBoardCapability;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.PotCapability;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.SteamerCapability;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.StockpotCapability;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.TeapotCapability;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve.CandiedSkewerServeBehavior;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve.TeacupServeBehavior;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage.FruitBasketStorage;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage.TableStorage;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "kaleidoscope_cookery")
public class KaleidoscopeCookeryModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CompatRegistrar.cook("kaleidoscope_cookery:pot", PotCapability::new);
        CompatRegistrar.cook("kaleidoscope_cookery:stockpot", StockpotCapability::new);
        CompatRegistrar.cook("kaleidoscope_cookery:steamer", SteamerCapability::new);
        CompatRegistrar.cook("kaleidoscope_cookery:teapot", TeapotCapability::new);
        CompatRegistrar.cook("kaleidoscope_cookery:chopping_board", ChoppingBoardCapability::new);
    }

    @Override
    public void registerStorages() {
        CompatRegistrar.storage("kaleidoscope_cookery:table", TableStorage::new);
        CompatRegistrar.storage("kaleidoscope_cookery:fruit_basket", FruitBasketStorage::new);
    }

    @Override
    public void registerServeBehaviors() {
        CompatRegistrar.serve("kaleidoscope_cookery:teacup", TeacupServeBehavior::new);
        CompatRegistrar.serve("kaleidoscope_cookery:candied_skewer", CandiedSkewerServeBehavior::new);
    }
}
