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

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1.4.0";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // client -> server
        registrar.playToServer(BindRestaurantMessage.TYPE, BindRestaurantMessage.STREAM_CODEC, BindRestaurantMessage::handle);
        registrar.playToServer(SaveRecipeTreeMessage.TYPE, SaveRecipeTreeMessage.STREAM_CODEC, SaveRecipeTreeMessage::handle);
        registrar.playToServer(UpdateUnboundMenuMessage.Remove.TYPE, UpdateUnboundMenuMessage.Remove.STREAM_CODEC, UpdateUnboundMenuMessage.Remove::handle);
        registrar.playToServer(UpdateUnboundMenuMessage.Update.TYPE, UpdateUnboundMenuMessage.Update.STREAM_CODEC, UpdateUnboundMenuMessage.Update::handle);
        registrar.playToServer(BindMenuMessage.TYPE, BindMenuMessage.STREAM_CODEC, BindMenuMessage::handle);
        registrar.playToServer(SubmitOrdersMessage.TYPE, SubmitOrdersMessage.STREAM_CODEC, SubmitOrdersMessage::handle);
        registrar.playToServer(RequestRestaurantOrdersMessage.TYPE, RequestRestaurantOrdersMessage.STREAM_CODEC, RequestRestaurantOrdersMessage::handle);
        registrar.playToServer(CancelRestaurantOrderMessage.TYPE, CancelRestaurantOrderMessage.STREAM_CODEC, CancelRestaurantOrderMessage::handle);
        registrar.playToServer(SetRestockOrderCountMessage.TYPE, SetRestockOrderCountMessage.STREAM_CODEC, SetRestockOrderCountMessage::handle);
        registrar.playToServer(RestaurantActionMessage.TYPE, RestaurantActionMessage.STREAM_CODEC, RestaurantActionMessage::handle);

        // server -> client
        registrar.playToClient(RestaurantOrdersMessage.TYPE, RestaurantOrdersMessage.STREAM_CODEC, RestaurantOrdersMessage::handle);
        registrar.playToClient(RecipeCacheMessage.TYPE, RecipeCacheMessage.STREAM_CODEC, RecipeCacheMessage::handle);
        registrar.playToClient(RestaurantListMessage.TYPE, RestaurantListMessage.STREAM_CODEC, RestaurantListMessage::handle);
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
