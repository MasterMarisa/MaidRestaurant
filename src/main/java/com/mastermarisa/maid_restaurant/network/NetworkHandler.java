package com.mastermarisa.maid_restaurant.network;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.network.message.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1.8.0";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(MaidRestaurant.modLoc("network"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);
    private static int packetId = 0;

    public static void init() {
        CHANNEL.registerMessage(packetId++, BindRestaurantMessage.class, BindRestaurantMessage::encode, BindRestaurantMessage::decode, BindRestaurantMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, SaveRecipeTreeMessage.class, SaveRecipeTreeMessage::encode, SaveRecipeTreeMessage::decode, SaveRecipeTreeMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, UpdateMenuEntryMessage.Remove.class, UpdateMenuEntryMessage.Remove::encode, UpdateMenuEntryMessage.Remove::decode, UpdateMenuEntryMessage.Remove::handle, toServer());
        CHANNEL.registerMessage(packetId++, UpdateMenuEntryMessage.Update.class, UpdateMenuEntryMessage.Update::encode, UpdateMenuEntryMessage.Update::decode, UpdateMenuEntryMessage.Update::handle, toServer());
        CHANNEL.registerMessage(packetId++, BindMenuRestaurantMessage.class, BindMenuRestaurantMessage::encode, BindMenuRestaurantMessage::decode, BindMenuRestaurantMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, SubmitOrdersMessage.class, SubmitOrdersMessage::encode, SubmitOrdersMessage::decode, SubmitOrdersMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, RequestRestaurantOrdersMessage.class, RequestRestaurantOrdersMessage::encode, RequestRestaurantOrdersMessage::decode, RequestRestaurantOrdersMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, RestaurantOrdersMessage.class, RestaurantOrdersMessage::encode, RestaurantOrdersMessage::decode, RestaurantOrdersMessage::handle, toClient());
        CHANNEL.registerMessage(packetId++, CancelRestaurantOrderMessage.class, CancelRestaurantOrderMessage::encode, CancelRestaurantOrderMessage::decode, CancelRestaurantOrderMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, SetRestockOrderCountMessage.class, SetRestockOrderCountMessage::encode, SetRestockOrderCountMessage::decode, SetRestockOrderCountMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, RecipeCacheMessage.class, RecipeCacheMessage::encode, RecipeCacheMessage::decode, RecipeCacheMessage::handle, toClient());
        CHANNEL.registerMessage(packetId++, RestaurantActionMessage.class, RestaurantActionMessage::encode, RestaurantActionMessage::decode, RestaurantActionMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, RestaurantListMessage.class, RestaurantListMessage::encode, RestaurantListMessage::decode, RestaurantListMessage::handle, toClient());
        CHANNEL.registerMessage(packetId++, SelectZoneMessage.class, SelectZoneMessage::encode, SelectZoneMessage::decode, SelectZoneMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, UnsubscribeRestaurantOrdersMessage.class, UnsubscribeRestaurantOrdersMessage::encode, UnsubscribeRestaurantOrdersMessage::decode, UnsubscribeRestaurantOrdersMessage::handle, toServer());
        CHANNEL.registerMessage(packetId++, SetRestockOrderMaxBatchMessage.class, SetRestockOrderMaxBatchMessage::encode, SetRestockOrderMaxBatchMessage::decode, SetRestockOrderMaxBatchMessage::handle, toServer());
    }

    private static Optional<NetworkDirection> toServer() {
        return Optional.of(NetworkDirection.PLAY_TO_SERVER);
    }

    private static Optional<NetworkDirection> toClient() {
        return Optional.of(NetworkDirection.PLAY_TO_CLIENT);
    }

    public static void sendToClientPlayer(Object message, Player player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> (ServerPlayer)player), message);
    }

    public static void sendToTrackingEntity(Object message, Entity centerEntity) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> centerEntity), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    @SubscribeEvent
    public static void onSetupEvent(FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::init);
    }
}
