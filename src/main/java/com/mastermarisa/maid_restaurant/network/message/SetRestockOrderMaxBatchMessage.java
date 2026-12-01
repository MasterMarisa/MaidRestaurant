package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetRestockOrderMaxBatchMessage(int maxBatch) {
    public static void encode(SetRestockOrderMaxBatchMessage message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.maxBatch);
    }

    public static SetRestockOrderMaxBatchMessage decode(FriendlyByteBuf buf) {
        return new SetRestockOrderMaxBatchMessage(buf.readVarInt());
    }

    public static void handle(SetRestockOrderMaxBatchMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            ItemStack itemStack = player.getMainHandItem();
            if (itemStack.getItem() instanceof RestockOrderItem) {
                RestockOrderItem.setMaxBatch(itemStack, message.maxBatch);
            }
        });
        context.get().setPacketHandled(true);
    }
}
