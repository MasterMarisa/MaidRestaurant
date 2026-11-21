package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.PortableMenuItem;
import com.mastermarisa.maid_restaurant.item.UnboundMenuItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;

public record BindMenuMessage(String name) implements ModPacket {
    public static final CustomPacketPayload.Type<BindMenuMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("bind_menu"));
    public static final StreamCodec<FriendlyByteBuf, BindMenuMessage> STREAM_CODEC = ModPacket.codec(BindMenuMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.name);
    }

    public static BindMenuMessage decode(FriendlyByteBuf buf) {
        String name = buf.readUtf();
        return new BindMenuMessage(name);
    }

    public static void handle(BindMenuMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null && player.getMainHandItem().is(ModItems.UNBOUND_MENU.get())) {
                ItemStack itemInHand = player.getMainHandItem();
                Map<Integer, MenuEntry> map = UnboundMenuItem.getEntries(itemInHand);
                player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.PORTABLE_MENU.get().getDefaultInstance());
                UnboundMenuItem.setEntries(player.getMainHandItem(), map);
                PortableMenuItem.setRestaurantKey(player.getMainHandItem(),
                        new RestaurantKey(player.getUUID(), message.name), player.getName().getString());
            }
        });
    }
}
