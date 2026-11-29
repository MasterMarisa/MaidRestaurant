package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Supplier;

public record BindRestaurantMessage(@Nullable BlockPos pos, UUID restaurant) {
    public static void encode(BindRestaurantMessage message, FriendlyByteBuf buf) {
        BlockPos pos = message.pos;
        buf.writeBoolean(pos != null);
        if (pos != null) {
            buf.writeBlockPos(pos);
        }
        buf.writeUUID(message.restaurant);
    }

    public static BindRestaurantMessage decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
        return new BindRestaurantMessage(pos, buf.readUUID());
    }

    public static void handle(BindRestaurantMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            RestaurantRegistry registry = RestaurantRegistry.of(player);
            if (!registry.isOwner(message.restaurant, player.getUUID())) {
                player.displayClientMessage(RestaurantRegistry.failMessage(RestaurantRegistry.Fail.NOT_OWNER), true);
                return;
            }
            RestaurantRegistry.Entry entry = registry.find(message.restaurant);
            if (entry == null) {
                return;
            }
            BlockPos pos = message.pos;
            if (pos == null) {
                bindItem(player, entry);
            } else {
                bindCore(player, pos, entry);
            }        });
        context.get().setPacketHandled(true);
    }

    private static void bindItem(ServerPlayer player, RestaurantRegistry.Entry entry) {
        ItemStack itemStack = player.getMainHandItem();
        if (!itemStack.is(ModItems.CHEF_LICENSE.get())
                && !itemStack.is(ModItems.WAITER_LICENSE.get())
                && !itemStack.is(ModItems.RESTAURANT_MANUAL.get())) {
            return;
        }
        RestaurantKey.set(itemStack, entry.asKey(), player.getUUID(), player.getName().getString());
    }

    private static void bindCore(ServerPlayer player, BlockPos pos, RestaurantRegistry.Entry entry) {
        if (!(player.level().getBlockEntity(pos) instanceof RestaurantCoreBlockEntity blockEntity)) {
            return;
        }
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 64.0D) {
            return;
        }
        blockEntity.setRestaurant(entry.asKey(), player.getUUID());
    }
}
