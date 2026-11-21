package com.mastermarisa.maid_restaurant.event;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheReloadListener;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Registers the mod's server side reload listeners.
 */
@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class ServerReloadHandler {
    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new RecipeCacheReloadListener(event.getServerResources(), event.getRegistryAccess()));
    }
}
