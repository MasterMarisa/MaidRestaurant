package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.UnboundMenuItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.function.Supplier;

public record BindMenuMessage(String name) {
    public static void encode(BindMenuMessage message, FriendlyByteBuf buf) {
        buf.writeUtf(message.name);
    }

    public static BindMenuMessage decode(FriendlyByteBuf buf) {
        String name = buf.readUtf();
        return new BindMenuMessage(name);
    }

    public static void handle(BindMenuMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null || !player.getMainHandItem().is(ModItems.UNBOUND_MENU.get())) {
                return;
            }
            if (message.name.trim().isEmpty()) {
                return;
            }
            RestaurantRegistry.Result result = RestaurantRegistry.of(player)
                    .findOrCreate(player.getUUID(), message.name);
            if (!result.isSuccess()) {
                player.displayClientMessage(RestaurantRegistry.failMessage(result.fail()), true);
                return;
            }
            ItemStack itemInHand = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.PORTABLE_MENU.get().getDefaultInstance());
            Map<Integer, MenuEntry> map = UnboundMenuItem.getEntries(itemInHand);
            UnboundMenuItem.setEntries(player.getMainHandItem(), map);
            RestaurantKey.set(player.getMainHandItem(), result.entry().asKey(),
                    player.getUUID(), player.getName().getString());
        });
        context.get().setPacketHandled(true);
    }
}
