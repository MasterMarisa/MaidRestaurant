package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.guard.UnavailableEntry;

import java.util.List;
import java.util.function.Consumer;

public final class CompatModules {
    private CompatModules() {
    }

    public static void registerAll() {
        List<ICompatModule> modules = CompatModuleLoader.load();
        for (ICompatModule module : modules) {
            runPhase(module, "cook capability registration", ICompatModule::registerCookCapabilities);
            runPhase(module, "storage registration", ICompatModule::registerStorages);
            runPhase(module, "serve behavior registration", ICompatModule::registerServeBehaviors);
        }
        CompatGuard.logSummary(modules.size());
    }

    private static void runPhase(ICompatModule module, String phase, Consumer<ICompatModule> action) {
        try {
            action.accept(module);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.moduleFailed(module.getClass().getName(), phase, entryOf(module), throwable);
        }
    }

    private static UnavailableEntry entryOf(ICompatModule module) {
        RestaurantExtension extension = module.getClass().getAnnotation(RestaurantExtension.class);
        if (extension != null && extension.mods().length > 0) {
            String modId = extension.mods()[0];
            return UnavailableEntry.module(modId, CompatGuard.modDisplayName(modId));
        }
        return UnavailableEntry.module(null, module.getClass().getSimpleName());
    }
}
