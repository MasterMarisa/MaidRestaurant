package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetRestockOrderCountMessage(int count) {
    public static void encode(SetRestockOrderCountMessage message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.count);
    }

    public static SetRestockOrderCountMessage decode(FriendlyByteBuf buf) {
        return new SetRestockOrderCountMessage(buf.readVarInt());
    }

    public static void handle(SetRestockOrderCountMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            ItemStack itemStack = player.getMainHandItem();
            if (itemStack.getItem() instanceof RestockOrderItem) {
                RestockOrderItem.setCount(itemStack, message.count);
            }
        });
        context.get().setPacketHandled(true);
    }
}
