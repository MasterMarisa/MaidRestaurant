package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.item.ZoneSelectionHandler;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectZoneMessage(ZoneSlot slot, Action action) implements ModPacket {
    public enum Action {
        CUBOID, POINTSET
    }

    public static final CustomPacketPayload.Type<SelectZoneMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("select_zone"));
    public static final StreamCodec<FriendlyByteBuf, SelectZoneMessage> STREAM_CODEC = ModPacket.codec(SelectZoneMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(this.slot);
        buf.writeEnum(this.action);
    }

    public static SelectZoneMessage decode(FriendlyByteBuf buf) {
        return new SelectZoneMessage(buf.readEnum(ZoneSlot.class), buf.readEnum(Action.class));
    }

    public static void handle(SelectZoneMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) {
                return;
            }
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) {
                return;
            }
            switch (message.action) {
                case CUBOID -> ZoneSelectionHandler.start(player, stack, message.slot, false);
                case POINTSET -> ZoneSelectionHandler.start(player, stack, message.slot, true);
            }
        });
    }
}
