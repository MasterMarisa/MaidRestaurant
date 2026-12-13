package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.api.ICompatModule;

public final class CompatModules {
    private CompatModules() {
    }

    public static void registerAll() {
        for (ICompatModule module : CompatModuleLoader.load()) {
            module.registerCookCapabilities();
            module.registerStorages();
            module.registerServeBehaviors();
        }
    }
}
