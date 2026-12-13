package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.compat.sable.SableCompat;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.cook.CraftingTableCapability;
import com.mastermarisa.maid_restaurant.core.serve.PlaceBlockServeBehavior;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.core.serve.StorageServeBehavior;
import com.mastermarisa.maid_restaurant.core.storage.CommonStorage;
import com.mastermarisa.maid_restaurant.core.storage.CreativeCrateStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.guard.UnavailableEntry;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings("all")
@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class CommonRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("MaidRestaurant/Compat");

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(CommonRegistry::registerAll);
    }

    private static void registerAll() {
        AbstractZone.registerAll();

        CookCapabilityRegistry.register(new CraftingTableCapability());

        MaidStorageRegistry.register(new CommonStorage());
        MaidStorageRegistry.register(new CreativeCrateStorage());

        ServeBehaviorRegistry.register(new StorageServeBehavior());
        ServeBehaviorRegistry.register(new PlaceBlockServeBehavior());

        CompatModules.registerAll();

        runCompat("sable", () -> SableCompat.bootstrap());
    }

    private static void runCompat(String modId, Runnable action) {
        if (!ModList.get().isLoaded(modId)) {
            LOGGER.info("Skipping integration with '{}' (mod not loaded)", modId);
            return;
        }
        try {
            action.run();
            LOGGER.info("Enabled integration with '{}'", modId);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.moduleFailed(modId, "integration bootstrap",
                    UnavailableEntry.module(modId, CompatGuard.modDisplayName(modId)), throwable);
        }
    }
}
