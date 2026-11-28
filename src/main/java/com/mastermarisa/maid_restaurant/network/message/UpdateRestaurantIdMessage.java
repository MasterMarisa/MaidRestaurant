package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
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
            if (player == null) {
                return;
            }
            ItemStack itemStack = player.getMainHandItem();
            if (!itemStack.is(ModItems.CHEF_LICENSE.get())
                    && !itemStack.is(ModItems.WAITER_LICENSE.get())
                    && !itemStack.is(ModItems.RESTAURANT_MANUAL.get())) {
                return;
            }
            if (packet.name.trim().isEmpty()) {
                return;
            }
            RestaurantRegistry.Result result = RestaurantRegistry.of(player)
                    .findOrCreate(player.getUUID(), packet.name);
            if (!result.isSuccess()) {
                player.displayClientMessage(RestaurantRegistry.failMessage(result.fail()), true);
                return;
            }
            RestaurantKey.set(itemStack, result.entry().asKey(), player.getUUID(), player.getName().getString());
        });
        context.get().setPacketHandled(true);
    }
}
