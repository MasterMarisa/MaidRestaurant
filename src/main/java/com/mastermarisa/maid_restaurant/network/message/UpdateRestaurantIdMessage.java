package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.ChefLicenseItem;
import com.mastermarisa.maid_restaurant.item.RestaurantManualItem;
import com.mastermarisa.maid_restaurant.item.WaiterLicenseItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpdateRestaurantIdMessage(String name) {
    public static void encode(UpdateRestaurantIdMessage packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.name);
    }

    public static UpdateRestaurantIdMessage decode(FriendlyByteBuf buf) {
        return new UpdateRestaurantIdMessage(buf.readUtf());
    }

    public static void handle(UpdateRestaurantIdMessage packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) {
                ItemStack itemStack = player.getMainHandItem();
                String ownerName = player.getName().getString();
                RestaurantKey restaurant = new RestaurantKey(player.getUUID(), packet.name);
                if (itemStack.is(ModItems.CHEF_LICENSE.get())) {
                    ChefLicenseItem.setRestaurantKey(itemStack, restaurant, ownerName);
                }
                if (itemStack.is(ModItems.WAITER_LICENSE.get())) {
                    WaiterLicenseItem.setRestaurantKey(itemStack, restaurant, ownerName);
                }
                if (itemStack.is(ModItems.RESTAURANT_MANUAL.get())) {
                    RestaurantManualItem.setRestaurantKey(itemStack, restaurant, ownerName);
                }
            }
        });
        context.get().setPacketHandled(true);
    }
}
