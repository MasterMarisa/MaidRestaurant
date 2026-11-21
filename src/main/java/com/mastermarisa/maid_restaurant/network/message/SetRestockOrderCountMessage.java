package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetRestockOrderCountMessage(int count) implements ModPacket {
    public static final CustomPacketPayload.Type<SetRestockOrderCountMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("set_restock_order_count"));
    public static final StreamCodec<FriendlyByteBuf, SetRestockOrderCountMessage> STREAM_CODEC = ModPacket.codec(SetRestockOrderCountMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.count);
    }

    public static SetRestockOrderCountMessage decode(FriendlyByteBuf buf) {
        return new SetRestockOrderCountMessage(buf.readVarInt());
    }

    public static void handle(SetRestockOrderCountMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) {
                return;
            }
            ItemStack itemStack = player.getMainHandItem();
            if (itemStack.getItem() instanceof RestockOrderItem) {
                RestockOrderItem.setCount(itemStack, message.count);
            }
        });
    }
}
