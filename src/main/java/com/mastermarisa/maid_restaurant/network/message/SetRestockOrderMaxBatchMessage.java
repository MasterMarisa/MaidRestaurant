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

public record SetRestockOrderMaxBatchMessage(int maxBatch) implements ModPacket {
    public static final CustomPacketPayload.Type<SetRestockOrderMaxBatchMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("set_restock_order_max_batch"));
    public static final StreamCodec<FriendlyByteBuf, SetRestockOrderMaxBatchMessage> STREAM_CODEC = ModPacket.codec(SetRestockOrderMaxBatchMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.maxBatch);
    }

    public static SetRestockOrderMaxBatchMessage decode(FriendlyByteBuf buf) {
        return new SetRestockOrderMaxBatchMessage(buf.readVarInt());
    }

    public static void handle(SetRestockOrderMaxBatchMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) {
                return;
            }
            ItemStack itemStack = player.getMainHandItem();
            if (itemStack.getItem() instanceof RestockOrderItem) {
                RestockOrderItem.setMaxBatch(itemStack, message.maxBatch);
            }
        });
    }
}
