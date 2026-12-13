package com.mastermarisa.maid_restaurant.network;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheBuilder;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.network.message.RecipeCacheMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RecipeCacheSync {
    private RecipeCacheSync() {
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();

        byte[] snapshot;
        try {
            if (RecipeCacheBuilder.isEmpty()) {
                RecipeCacheBuilder.buildCache(server.getRecipeManager(), server.registryAccess());
            }
            snapshot = RecipeCacheBuilder.createSnapshot();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.error("Failed to build or serialize the recipe cache; players keep the previous cache.", throwable);
            return;
        }

        RecipeCacheMessage message = new RecipeCacheMessage(snapshot);

        for (ServerPlayer player : event.getPlayers()) {
            if (server.isSingleplayer() && server.isSingleplayerOwner(player.getGameProfile())) {
                continue;
            }
            NetworkHandler.sendToClientPlayer(message, player);
        }
    }
}
