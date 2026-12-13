package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.cook.CraftingTableCapability;
import com.mastermarisa.maid_restaurant.core.serve.PlaceBlockServeBehavior;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.core.serve.StorageServeBehavior;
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
    }
}
