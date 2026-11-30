package com.mastermarisa.maid_restaurant.network;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.request.RestaurantOrdersChangedEvent;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.item.RestaurantManualItem;
import com.mastermarisa.maid_restaurant.network.message.RestaurantOrdersMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public final class RestaurantOrderSync {
    private static final int PUSH_INTERVAL = 10;
    private static final Map<ServerLevel, Set<UUID>> PENDING = new HashMap<>();
    private static final Map<ServerLevel, Map<UUID, UUID>> VIEWERS = new HashMap<>();

    private RestaurantOrderSync() {
    }

    public static void subscribe(ServerPlayer player, RestaurantKey restaurant) {
        VIEWERS.computeIfAbsent(player.serverLevel(), level -> new HashMap<>())
                .put(player.getUUID(), restaurant.uuid());
    }

    public static void unsubscribe(ServerPlayer player) {
        Map<UUID, UUID> viewers = VIEWERS.get(player.serverLevel());
        if (viewers != null) {
            viewers.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onOrdersChanged(RestaurantOrdersChangedEvent event) {
        PENDING.computeIfAbsent(event.getLevel(), level -> new HashSet<>()).add(event.getRestaurant());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }
        if (event.getServer().getTickCount() % PUSH_INTERVAL != 0) {
            return;
        }
        for (ServerLevel level : new ArrayList<>(PENDING.keySet())) {
            Set<UUID> restaurants = PENDING.remove(level);
            Map<UUID, UUID> viewers = VIEWERS.get(level);
            if (restaurants == null || restaurants.isEmpty() || viewers == null || viewers.isEmpty()) {
                continue;
            }
            Iterator<Map.Entry<UUID, UUID>> iterator = viewers.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, UUID> viewer = iterator.next();
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(viewer.getKey());
                if (player == null || player.serverLevel() != level) {
                    iterator.remove();
                    continue;
                }
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof RestaurantManualItem)) {
                    iterator.remove();
                    continue;
                }
                RestaurantKey restaurant = RestaurantKey.get(stack);
                if (restaurant.isEmpty() || !restaurant.uuid().equals(viewer.getValue())) {
                    iterator.remove();
                    continue;
                }
                if (restaurants.contains(viewer.getValue())) {
                    NetworkHandler.sendToClientPlayer(RestaurantOrdersMessage.of(level, restaurant, 0), player);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID player = event.getEntity().getUUID();
        for (Map<UUID, UUID> viewers : VIEWERS.values()) {
            viewers.remove(player);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            VIEWERS.remove(level);
            PENDING.remove(level);
        }
    }
}
