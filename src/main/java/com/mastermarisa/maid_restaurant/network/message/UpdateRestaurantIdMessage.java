package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.ChefLicenseItem;
import com.mastermarisa.maid_restaurant.item.RestaurantManualItem;
import com.mastermarisa.maid_restaurant.item.WaiterLicenseItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UpdateRestaurantIdMessage(String name) implements ModPacket {
    public static final CustomPacketPayload.Type<UpdateRestaurantIdMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("update_restaurant_id"));
    public static final StreamCodec<FriendlyByteBuf, UpdateRestaurantIdMessage> STREAM_CODEC = ModPacket.codec(UpdateRestaurantIdMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.name);
    }

    public static UpdateRestaurantIdMessage decode(FriendlyByteBuf buf) {
        return new UpdateRestaurantIdMessage(buf.readUtf());
    }

    public static void handle(UpdateRestaurantIdMessage packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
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
    }
}
