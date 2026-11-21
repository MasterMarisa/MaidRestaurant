package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.capability.CraftingTableCapability;
import com.mastermarisa.maid_restaurant.core.order.RestockOrderProcessor;
import com.mastermarisa.maid_restaurant.core.order.SpecialOrderRegistry;
import com.mastermarisa.maid_restaurant.core.storage.CommonStorage;
import com.mastermarisa.maid_restaurant.core.storage.CreativeCrateStorage;
import com.mastermarisa.maid_restaurant.core.storage.StorageRegistry;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common side bootstrap.
 * <p>
 * The third party integrations are declared as optional dependencies, so every compat entry point is only touched after
 * checking that the other mod is actually loaded. Keeping the calls behind such a check also keeps their classes out of
 * the JVM until the mod is present, which is what makes the optional dependency safe (a static reference in this class
 * would otherwise force class loading and fail with {@link NoClassDefFoundError}).
 */
@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class CommonRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("MaidRestaurant/Compat");

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(CommonRegistry::registerSerializers);
        event.enqueueWork(CommonRegistry::registerCapabilities);
        event.enqueueWork(CommonRegistry::registerStorages);
        event.enqueueWork(CommonRegistry::registerOrders);
    }

    private static void registerSerializers() {
        AbstractZone.registerAll();
    }

    private static void registerCapabilities() {
        CapabilityRegistry.register(new CraftingTableCapability());

        runCompat("kaleidoscope_cookery", () ->
                com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.KaleidoscopeCookeryCompat.registerCapabilities());
        runCompat("kaleidoscope_tavern", () ->
                com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.KaleidoscopeTavernCompat.registerCapabilities());
        runCompat("bakeries", () ->
                com.mastermarisa.maid_restaurant.compat.bakeries.BakeriesCompat.registerCapabilities());
        runCompat("farmersdelight", () ->
                com.mastermarisa.maid_restaurant.compat.farmersdelight.FarmersDelightCompat.registerCapabilities());
    }

    private static void registerStorages() {
        StorageRegistry.register(new CommonStorage());
        StorageRegistry.register(new CreativeCrateStorage());

        runCompat("kaleidoscope_cookery", () ->
                com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.KaleidoscopeCookeryCompat.registerStorages());
        runCompat("ae2", () ->
                com.mastermarisa.maid_restaurant.compat.ae2.AE2Compat.registerStorages());
        runCompat("refinedstorage", () ->
                com.mastermarisa.maid_restaurant.compat.rs.RSCompat.registerStorages());
    }

    private static void registerOrders() {
        SpecialOrderRegistry.register(new RestockOrderProcessor());
    }

    /**
     * Runs a compat registration hook only when the owning mod is loaded, logging (instead of crashing) if the hook
     * itself fails so one broken integration cannot take the whole mod down.
     */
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
