package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.menu.MenuAccess;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record BindMenuRestaurantMessage(UUID restaurant) {
    public static void encode(BindMenuRestaurantMessage message, FriendlyByteBuf buf) {
        buf.writeUUID(message.restaurant);
    }

    public static BindMenuRestaurantMessage decode(FriendlyByteBuf buf) {
        return new BindMenuRestaurantMessage(buf.readUUID());
    }

    public static void handle(BindMenuRestaurantMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            ItemStack itemInHand = player.getMainHandItem();
            if (!MenuAccess.isMenu(itemInHand)) {
                return;
            }
            if (!MenuAccess.canEdit(player, itemInHand)) {
                MenuAccess.notifyDenied(player);
                return;
            }
            if (RestaurantKey.NONE.equals(message.restaurant())) {
                RestaurantKey.clear(itemInHand);
                return;
            }
            RestaurantRegistry registry = RestaurantRegistry.of(player);
            if (!registry.isOwner(message.restaurant(), player.getUUID())) {
                player.displayClientMessage(RestaurantRegistry.failMessage(RestaurantRegistry.Fail.NOT_OWNER), true);
                return;
            }
            RestaurantRegistry.Entry entry = registry.find(message.restaurant());
            if (entry == null) {
                return;
            }
            RestaurantKey.set(itemInHand, entry.asKey(), player.getUUID(), player.getName().getString());
        });
        context.get().setPacketHandled(true);
    }
}
