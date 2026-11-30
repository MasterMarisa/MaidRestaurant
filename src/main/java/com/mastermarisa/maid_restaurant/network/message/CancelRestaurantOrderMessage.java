package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record CancelRestaurantOrderMessage(boolean cooking, UUID id) {
    public static void encode(CancelRestaurantOrderMessage message, FriendlyByteBuf buf) {
        buf.writeBoolean(message.cooking);
        buf.writeUUID(message.id);
    }

    public static CancelRestaurantOrderMessage decode(FriendlyByteBuf buf) {
        boolean cooking = buf.readBoolean();
        UUID id = buf.readUUID();
        return new CancelRestaurantOrderMessage(cooking, id);
    }

    public static void handle(CancelRestaurantOrderMessage message, Supplier<NetworkEvent.Context> context) {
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
        context.get().setPacketHandled(true);
    }
}
