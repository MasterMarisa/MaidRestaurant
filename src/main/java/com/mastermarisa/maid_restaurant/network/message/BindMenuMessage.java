package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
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
import java.util.UUID;

public record BindMenuMessage(UUID restaurant) implements ModPacket {
    public static final CustomPacketPayload.Type<BindMenuMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("bind_menu"));
    public static final StreamCodec<FriendlyByteBuf, BindMenuMessage> STREAM_CODEC = ModPacket.codec(BindMenuMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.restaurant);
    }

    public static BindMenuMessage decode(FriendlyByteBuf buf) {
        return new BindMenuMessage(buf.readUUID());
    }

    public static void handle(BindMenuMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null || !player.getMainHandItem().is(ModItems.UNBOUND_MENU.get())) {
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
            ItemStack itemInHand = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.PORTABLE_MENU.get().getDefaultInstance());
            Map<Integer, MenuEntry> map = UnboundMenuItem.getEntries(itemInHand);
            UnboundMenuItem.setEntries(player.getMainHandItem(), map);
            RestaurantKey.set(player.getMainHandItem(), entry.asKey(),
                    player.getUUID(), player.getName().getString());
        });
    }
}
