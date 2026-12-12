package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery;

import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.cook.*;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve.CandiedSkewerServeBehavior;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve.TeacupServeBehavior;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage.FruitBasketStorage;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.storage.TableStorage;
import net.minecraftforge.fml.ModList;

public class KaleidoscopeCookeryCompat {
    public static final boolean LOADED = ModList.get().isLoaded("kaleidoscope_cookery");

    public static void registerCapabilities() {
        if (LOADED) {
            PotCapability.register();
            StockpotCapability.register();
            SteamerCapability.register();
            TeapotCapability.register();
            ChoppingBoardCapability.register();
        }
    }

    public static void registerStorages() {
        if (LOADED) {
            TableStorage.register();
            FruitBasketStorage.register();
        }
    }

    public static void registerServeBehaviors() {
        if (LOADED) {
            TeacupServeBehavior.register();
            CandiedSkewerServeBehavior.register();
        }
    }
}
