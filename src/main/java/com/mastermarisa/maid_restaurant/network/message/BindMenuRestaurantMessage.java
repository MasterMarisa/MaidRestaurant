package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.menu.MenuAccess;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record BindMenuRestaurantMessage(UUID restaurant) implements ModPacket {
    public static final CustomPacketPayload.Type<BindMenuRestaurantMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("bind_menu_restaurant"));
    public static final StreamCodec<FriendlyByteBuf, BindMenuRestaurantMessage> STREAM_CODEC = ModPacket.codec(BindMenuRestaurantMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.restaurant);
    }

    public static BindMenuRestaurantMessage decode(FriendlyByteBuf buf) {
        return new BindMenuRestaurantMessage(buf.readUUID());
    }

    public static void handle(BindMenuRestaurantMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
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
    }
}
