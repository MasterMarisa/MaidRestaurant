package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.network.RestaurantOrderSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UnsubscribeRestaurantOrdersMessage() {
    public static void encode(UnsubscribeRestaurantOrdersMessage message, FriendlyByteBuf buf) {
    }

    public static UnsubscribeRestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        return new UnsubscribeRestaurantOrdersMessage();
    }

    public static void handle(UnsubscribeRestaurantOrdersMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) {
                RestaurantOrderSync.unsubscribe(player);
            }
        });
        context.get().setPacketHandled(true);
    }
}
