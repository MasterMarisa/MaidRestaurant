package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetCoreRestaurantMessage(BlockPos pos, String name) {
    public static void encode(SetCoreRestaurantMessage message, FriendlyByteBuf buf) {
        buf.writeBlockPos(message.pos);
        buf.writeUtf(message.name);
    }

    public static SetCoreRestaurantMessage decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String name = buf.readUtf();
        return new SetCoreRestaurantMessage(pos, name);
    }

    public static void handle(SetCoreRestaurantMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            if (!(player.level().getBlockEntity(message.pos) instanceof RestaurantCoreBlockEntity blockEntity)) {
                return;
            }
            if (player.distanceToSqr(message.pos.getX() + 0.5D, message.pos.getY() + 0.5D, message.pos.getZ() + 0.5D) > 64.0D) {
                return;
            }
            RestaurantKey restaurant = message.name.isEmpty()
                    ? null : new RestaurantKey(player.getUUID(), message.name);
            blockEntity.setRestaurant(restaurant);
        });
        context.get().setPacketHandled(true);
    }
}
