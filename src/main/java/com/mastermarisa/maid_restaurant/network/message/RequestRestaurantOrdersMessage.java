package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.RestaurantManualItem;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RequestRestaurantOrdersMessage() {
    public static void encode(RequestRestaurantOrdersMessage message, FriendlyByteBuf buf) {
    }

    public static RequestRestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        return new RequestRestaurantOrdersMessage();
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
            RestaurantKey restaurant = RestaurantManualItem.getRestaurantKey(itemStack);
            if (restaurant.isEmpty()) {
                return;
            }
            NetworkHandler.sendToClientPlayer(RestaurantOrdersMessage.of(player.serverLevel(), restaurant), player);
        });
        context.get().setPacketHandled(true);
    }
}
