package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetCoreRestaurantMessage(BlockPos pos, String name) implements ModPacket {
    public static final CustomPacketPayload.Type<SetCoreRestaurantMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("set_core_restaurant"));
    public static final StreamCodec<FriendlyByteBuf, SetCoreRestaurantMessage> STREAM_CODEC = ModPacket.codec(SetCoreRestaurantMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeUtf(this.name);
    }

    public static SetCoreRestaurantMessage decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String name = buf.readUtf();
        return new SetCoreRestaurantMessage(pos, name);
    }

    public static void handle(SetCoreRestaurantMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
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
    }
}
