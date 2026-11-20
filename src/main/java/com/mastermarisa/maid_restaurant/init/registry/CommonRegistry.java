package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.capability.CraftingTableCapability;
import com.mastermarisa.maid_restaurant.compat.ae2.AE2Compat;
import com.mastermarisa.maid_restaurant.compat.bakeries.BakeriesCompat;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.FarmersDelightCompat;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.KaleidoscopeCookeryCompat;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.KaleidoscopeTavernCompat;
import com.mastermarisa.maid_restaurant.compat.rs.RSCompat;
import com.mastermarisa.maid_restaurant.core.order.RestockOrderProcessor;
import com.mastermarisa.maid_restaurant.core.order.SpecialOrderRegistry;
import com.mastermarisa.maid_restaurant.core.storage.CommonStorage;
import com.mastermarisa.maid_restaurant.core.storage.CreativeCrateStorage;
import com.mastermarisa.maid_restaurant.core.storage.StorageRegistry;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CommonRegistry {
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
        KaleidoscopeCookeryCompat.registerCapabilities();
        KaleidoscopeTavernCompat.registerCapabilities();
        BakeriesCompat.registerCapabilities();
        FarmersDelightCompat.registerCapabilities();
    }

    private static void registerStorages() {
        StorageRegistry.register(new CommonStorage());
        StorageRegistry.register(new CreativeCrateStorage());
        KaleidoscopeCookeryCompat.registerStorages();
        AE2Compat.registerStorages();
        RSCompat.registerStorages();
    }

    private static void registerOrders() {
        SpecialOrderRegistry.register(new RestockOrderProcessor());
    }
}
