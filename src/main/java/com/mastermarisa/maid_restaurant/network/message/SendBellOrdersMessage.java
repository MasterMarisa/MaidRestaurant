package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.menu.OrderEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.BellMenuItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record SendBellOrdersMessage(RestaurantKey restaurant, List<OrderEntry> orders) implements ModPacket {
    public static final CustomPacketPayload.Type<SendBellOrdersMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("send_bell_orders"));
    public static final StreamCodec<FriendlyByteBuf, SendBellOrdersMessage> STREAM_CODEC = ModPacket.codec(SendBellOrdersMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.restaurant.owner());
        buf.writeUtf(this.restaurant.name());
        buf.writeCollection(this.orders, (buffer, entry) -> buffer.writeNbt(entry.serializeNBT()));
    }

    public static SendBellOrdersMessage decode(FriendlyByteBuf buf) {
        RestaurantKey restaurant = new RestaurantKey(buf.readUUID(), buf.readUtf());
        List<OrderEntry> orders = buf.readList(buffer -> OrderEntry.fromNBT(buffer.readNbt()));
        return new SendBellOrdersMessage(restaurant, orders);
    }

    public static void handle(SendBellOrdersMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null) {
                ItemStack itemInHand = player.getMainHandItem();
                RestaurantKey restaurant = BellMenuItem.getRestaurantKey(itemInHand);
                if (itemInHand.is(ModItems.BELL_MENU.get()) && restaurant.equals(message.restaurant)) {
                    BellMenuItem.setOrderEntries(itemInHand, message.orders());
                }
            }
        });
    }
}
