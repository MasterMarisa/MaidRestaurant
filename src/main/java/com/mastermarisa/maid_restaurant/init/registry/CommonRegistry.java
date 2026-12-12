package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.compat.ae2.AE2Compat;
import com.mastermarisa.maid_restaurant.compat.aeronautics.AeronauticsCompat;
import com.mastermarisa.maid_restaurant.compat.bakeries.BakeriesCompat;
import com.mastermarisa.maid_restaurant.compat.create.CreateCompat;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.FarmersDelightCompat;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.KaleidoscopeCookeryCompat;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.KaleidoscopeTavernCompat;
import com.mastermarisa.maid_restaurant.compat.rs.RSCompat;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.cook.CraftingTableCapability;
import com.mastermarisa.maid_restaurant.core.storage.CommonStorage;
import com.mastermarisa.maid_restaurant.core.storage.CreativeCrateStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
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
        event.enqueueWork(CommonRegistry::registerSerializers);
        event.enqueueWork(CommonRegistry::registerCapabilities);
        event.enqueueWork(CommonRegistry::registerStorages);
        event.enqueueWork(CommonRegistry::registerIntegrations);
    }

    private static void registerSerializers() {
        AbstractZone.registerAll();
    }

    private static void registerCapabilities() {
        CookCapabilityRegistry.register(new CraftingTableCapability());

        runCompat("kaleidoscope_cookery", () -> KaleidoscopeCookeryCompat.registerCapabilities());
        runCompat("kaleidoscope_tavern", () -> KaleidoscopeTavernCompat.registerCapabilities());
        runCompat("bakeries", () -> BakeriesCompat.registerCapabilities());
        runCompat("farmersdelight", () -> FarmersDelightCompat.registerCapabilities());
    }

    private static void registerStorages() {
        MaidStorageRegistry.register(new CommonStorage());
        MaidStorageRegistry.register(new CreativeCrateStorage());

        runCompat("kaleidoscope_cookery", () -> KaleidoscopeCookeryCompat.registerStorages());
        runCompat("create", () -> CreateCompat.registerStorages());
        runCompat("ae2", () -> AE2Compat.registerStorages());
        runCompat("refinedstorage", () -> RSCompat.registerStorages());
    }

    private static void registerIntegrations() {
        runCompat("aeronautics", () -> AeronauticsCompat.bootstrap());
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
            LOGGER.error("Failed to initialise the integration with '{}'; continuing without it", modId, throwable);
        }
    }
}
