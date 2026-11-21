package com.mastermarisa.maid_restaurant.network;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.network.message.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * All mod packets. 1.20.1 registered them on a {@code SimpleChannel}; 1.21.1 registers typed payloads on the mod bus.
 */
@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1.0.0";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // client -> server
        registrar.playToServer(UpdateRestaurantIdMessage.TYPE, UpdateRestaurantIdMessage.STREAM_CODEC, UpdateRestaurantIdMessage::handle);
        registrar.playToServer(SaveRecipeTreeMessage.TYPE, SaveRecipeTreeMessage.STREAM_CODEC, SaveRecipeTreeMessage::handle);
        registrar.playToServer(UpdateUnboundMenuMessage.Remove.TYPE, UpdateUnboundMenuMessage.Remove.STREAM_CODEC, UpdateUnboundMenuMessage.Remove::handle);
        registrar.playToServer(UpdateUnboundMenuMessage.Update.TYPE, UpdateUnboundMenuMessage.Update.STREAM_CODEC, UpdateUnboundMenuMessage.Update::handle);
        registrar.playToServer(BindMenuMessage.TYPE, BindMenuMessage.STREAM_CODEC, BindMenuMessage::handle);
        registrar.playToServer(SendPortableOrdersMessage.TYPE, SendPortableOrdersMessage.STREAM_CODEC, SendPortableOrdersMessage::handle);
        registrar.playToServer(SendBellOrdersMessage.TYPE, SendBellOrdersMessage.STREAM_CODEC, SendBellOrdersMessage::handle);
        registrar.playToServer(SendExclusiveOrdersMessage.TYPE, SendExclusiveOrdersMessage.STREAM_CODEC, SendExclusiveOrdersMessage::handle);
        registrar.playToServer(StartSelectTargetsMessage.TYPE, StartSelectTargetsMessage.STREAM_CODEC, StartSelectTargetsMessage::handle);
        registrar.playToServer(RequestRestaurantOrdersMessage.TYPE, RequestRestaurantOrdersMessage.STREAM_CODEC, RequestRestaurantOrdersMessage::handle);
        registrar.playToServer(CancelRestaurantOrderMessage.TYPE, CancelRestaurantOrderMessage.STREAM_CODEC, CancelRestaurantOrderMessage::handle);
        registrar.playToServer(SetCoreRestaurantMessage.TYPE, SetCoreRestaurantMessage.STREAM_CODEC, SetCoreRestaurantMessage::handle);
        registrar.playToServer(SetRestockOrderCountMessage.TYPE, SetRestockOrderCountMessage.STREAM_CODEC, SetRestockOrderCountMessage::handle);

        // server -> client
        registrar.playToClient(RestaurantOrdersMessage.TYPE, RestaurantOrdersMessage.STREAM_CODEC, RestaurantOrdersMessage::handle);
    }

    public static void sendToClientPlayer(ModPacket message, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, message);
        }
    }

    public static void sendToTrackingEntity(ModPacket message, Entity centerEntity) {
        PacketDistributor.sendToPlayersTrackingEntity(centerEntity, message);
    }

    public static void sendToServer(ModPacket message) {
        PacketDistributor.sendToServer(message);
    }
}
