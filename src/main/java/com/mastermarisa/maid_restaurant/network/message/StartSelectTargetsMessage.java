package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.ExclusiveMenuItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record StartSelectTargetsMessage() implements ModPacket {
    public static final CustomPacketPayload.Type<StartSelectTargetsMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("start_select_targets"));
    public static final StreamCodec<FriendlyByteBuf, StartSelectTargetsMessage> STREAM_CODEC = ModPacket.codec(StartSelectTargetsMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public static StartSelectTargetsMessage decode(FriendlyByteBuf buf) {
        return new StartSelectTargetsMessage();
    }

    public static void handle(StartSelectTargetsMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null) {
                ItemStack itemInHand = player.getMainHandItem();
                if (itemInHand.is(ModItems.EXCLUSIVE_MENU.get())) {
                    ExclusiveMenuItem.setSelectingTargets(itemInHand, true);
                    ExclusiveMenuItem.setTargets(itemInHand, List.of());
                }
            }
        });
    }
}
