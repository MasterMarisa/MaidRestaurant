package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.RestaurantOrderSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestRestaurantOrdersMessage(int requestId) implements ModPacket {
    public static final CustomPacketPayload.Type<RequestRestaurantOrdersMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("request_restaurant_orders"));
    public static final StreamCodec<FriendlyByteBuf, RequestRestaurantOrdersMessage> STREAM_CODEC = ModPacket.codec(RequestRestaurantOrdersMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.requestId);
    }

    public static RequestRestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        return new RequestRestaurantOrdersMessage(buf.readVarInt());
    }

    public static void handle(RequestRestaurantOrdersMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) {
                return;
            }
            ItemStack itemStack = player.getMainHandItem();
            if (!itemStack.is(ModItems.RESTAURANT_MANUAL.get())) {
                return;
            }
            RestaurantKey restaurant = RestaurantKey.get(itemStack);
            if (restaurant.isEmpty()) {
                return;
            }
            RestaurantOrderSync.subscribe(player, restaurant);
            NetworkHandler.sendToClientPlayer(RestaurantOrdersMessage.of(player.serverLevel(), restaurant, message.requestId()), player);
        });
    }
}
