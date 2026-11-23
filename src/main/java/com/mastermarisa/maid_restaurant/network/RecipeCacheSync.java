package com.mastermarisa.maid_restaurant.network;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheBuilder;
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
        if (RecipeCacheBuilder.isEmpty()) {
            RecipeCacheBuilder.buildCache(server.getRecipeManager(), server.registryAccess());
        }

        byte[] snapshot = RecipeCacheBuilder.createSnapshot();
        RecipeCacheMessage message = new RecipeCacheMessage(snapshot);

        for (ServerPlayer player : event.getPlayers()) {
            // 单人/局域网主机的客户端和服务端共享同一份静态缓存，不需要覆盖
            if (server.isSingleplayer() && server.isSingleplayerOwner(player.getGameProfile())) {
                continue;
            }
            NetworkHandler.sendToClientPlayer(message, player);
        }
    }
}
