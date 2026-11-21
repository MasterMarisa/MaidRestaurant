package com.mastermarisa.maid_restaurant.core.request;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.List;
import java.util.function.Function;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class RequestBusTicker {
    private static final List<Function<ServerLevel, RequestBus<?>>> BUSES = List.of(
            CookingRequestBus::getInstance,
            ServingRequestBus::getInstance
    );

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        // 每 293 tick（约 15 秒）清理一次
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getGameTime() % 293 != 0) continue;

            for (var factory : BUSES) {
                factory.apply(level).cleanup(level);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            for (var factory : BUSES) {
                factory.apply(level).unload(level);
            }
        }
    }
}
