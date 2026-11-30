package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.RestaurantOrderSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RequestRestaurantOrdersMessage(int requestId) {
    public static void encode(RequestRestaurantOrdersMessage message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.requestId);
    }

    public static RequestRestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        return new RequestRestaurantOrdersMessage(buf.readVarInt());
    }

    public static void handle(RequestRestaurantOrdersMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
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
        context.get().setPacketHandled(true);
    }
}
