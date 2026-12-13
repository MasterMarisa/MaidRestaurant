package com.mastermarisa.maid_restaurant.event;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheBuilder;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class RecipeCacheHandler {
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (RecipeCacheBuilder.isEmpty()) {
            build(event.getServer(), event.getServer().registryAccess());
        }
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            build(server, event.getRegistryAccess());
        }
    }

    private static void build(MinecraftServer server, HolderLookup.Provider registries) {
        try {
            RecipeCacheBuilder.buildCache(server.getRecipeManager(), registries);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.error("Failed to rebuild the recipe cache; keeping the previous cache. "
                    + "Cooking guide recipe list may be stale until the next reload.", throwable);
        }
    }
}
