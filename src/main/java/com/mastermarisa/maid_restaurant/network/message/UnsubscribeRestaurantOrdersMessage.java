package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import com.mastermarisa.maid_restaurant.network.RestaurantOrderSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UnsubscribeRestaurantOrdersMessage() implements ModPacket {
    public static final CustomPacketPayload.Type<UnsubscribeRestaurantOrdersMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("unsubscribe_restaurant_orders"));
    public static final StreamCodec<FriendlyByteBuf, UnsubscribeRestaurantOrdersMessage> STREAM_CODEC = ModPacket.codec(UnsubscribeRestaurantOrdersMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
    }

    public static UnsubscribeRestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        return new UnsubscribeRestaurantOrdersMessage();
    }

    public static void handle(UnsubscribeRestaurantOrdersMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null) {
                RestaurantOrderSync.unsubscribe(player);
            }
        });
    }
}
