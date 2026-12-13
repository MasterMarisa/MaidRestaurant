package com.mastermarisa.maid_restaurant.network;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheBuilder;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.network.message.RecipeCacheMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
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

        for (ServerPlayer player : event.getRelevantPlayers().toList()) {
            // 单人/局域网主机的客户端和服务端共享同一份静态缓存，不需要覆盖
            if (server.isSingleplayer() && server.isSingleplayerOwner(player.getGameProfile())) {
                continue;
            }
            NetworkHandler.sendToClientPlayer(message, player);
        }
    }
}
