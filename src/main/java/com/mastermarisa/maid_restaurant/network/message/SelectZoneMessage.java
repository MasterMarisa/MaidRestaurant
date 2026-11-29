package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.item.ZoneSelectionHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SelectZoneMessage(ZoneSlot slot, Action action) {
    public enum Action {
        CUBOID, POINTSET
    }

    public static void encode(SelectZoneMessage message, FriendlyByteBuf buf) {
        buf.writeEnum(message.slot);
        buf.writeEnum(message.action);
    }

    public static SelectZoneMessage decode(FriendlyByteBuf buf) {
        return new SelectZoneMessage(buf.readEnum(ZoneSlot.class), buf.readEnum(Action.class));
    }

    public static void handle(SelectZoneMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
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
        context.get().setPacketHandled(true);
    }
}
