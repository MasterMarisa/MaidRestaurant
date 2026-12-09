package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.cook.CraftingTableCapability;
import com.mastermarisa.maid_restaurant.compat.ae2.AE2Compat;
import com.mastermarisa.maid_restaurant.compat.bakeries.BakeriesCompat;
import com.mastermarisa.maid_restaurant.compat.create.CreateCompat;
import com.mastermarisa.maid_restaurant.compat.farmersdelight.FarmersDelightCompat;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.KaleidoscopeCookeryCompat;
import com.mastermarisa.maid_restaurant.compat.kaleidoscope_tavern.KaleidoscopeTavernCompat;
import com.mastermarisa.maid_restaurant.compat.rs.RSCompat;
import com.mastermarisa.maid_restaurant.core.storage.CommonStorage;
import com.mastermarisa.maid_restaurant.core.storage.CreativeCrateStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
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
    }

    private static void registerSerializers() {
        AbstractZone.registerAll();
    }

    private static void registerCapabilities() {
        CookCapabilityRegistry.register(new CraftingTableCapability());
        KaleidoscopeCookeryCompat.registerCapabilities();
        KaleidoscopeTavernCompat.registerCapabilities();
        BakeriesCompat.registerCapabilities();
        FarmersDelightCompat.registerCapabilities();
    }

    private static void registerStorages() {
        MaidStorageRegistry.register(new CommonStorage());
        MaidStorageRegistry.register(new CreativeCrateStorage());
        KaleidoscopeCookeryCompat.registerStorages();
        CreateCompat.registerStorages();
        AE2Compat.registerStorages();
        RSCompat.registerStorages();
    }
}
