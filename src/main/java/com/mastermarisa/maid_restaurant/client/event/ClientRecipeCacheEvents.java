package com.mastermarisa.maid_restaurant.client.event;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheBuilder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID, value = Dist.CLIENT)
public final class ClientRecipeCacheEvents {
    private ClientRecipeCacheEvents() {
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RecipeCacheBuilder.clearCache();
    }
}
