package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record CancelRestaurantOrderMessage(boolean cooking, UUID id) implements ModPacket {
    public static final CustomPacketPayload.Type<CancelRestaurantOrderMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("cancel_restaurant_order"));
    public static final StreamCodec<FriendlyByteBuf, CancelRestaurantOrderMessage> STREAM_CODEC = ModPacket.codec(CancelRestaurantOrderMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.cooking);
        buf.writeUUID(this.id);
    }

    public static CancelRestaurantOrderMessage decode(FriendlyByteBuf buf) {
        boolean cooking = buf.readBoolean();
        UUID id = buf.readUUID();
        return new CancelRestaurantOrderMessage(cooking, id);
    }

    public static void handle(CancelRestaurantOrderMessage message, IPayloadContext context) {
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
            RestaurantRegistry registry = RestaurantRegistry.of(player);
            if (!registry.isOwner(restaurant.uuid(), player.getUUID())) {
                return;
            }
            registry.syncDisplay(itemStack);
            ServerLevel level = player.serverLevel();
            if (message.cooking) {
                CookingRequestBus.getInstance(level).cancel(restaurant.uuid(), message.id);
                ServingRequestBus.getInstance(level).cancel(restaurant.uuid(), message.id);
            } else {
                ServingRequestBus.getInstance(level).cancel(restaurant.uuid(), message.id);
            }
            NetworkHandler.sendToClientPlayer(RestaurantOrdersMessage.of(level, restaurant, 0), player);
        });
    }
}
