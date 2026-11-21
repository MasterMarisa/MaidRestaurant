package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.UnboundMenuItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;

public class UpdateUnboundMenuMessage {
    public record Remove(int index) implements ModPacket {
        public static final CustomPacketPayload.Type<Remove> TYPE =
                new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("update_unbound_menu_remove"));
        public static final StreamCodec<FriendlyByteBuf, Remove> STREAM_CODEC = ModPacket.codec(Remove::decode);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.index);
        }

        public static Remove decode(FriendlyByteBuf buf) {
            int index = buf.readVarInt();
            return new Remove(index);
        }

        public static void handle(Remove message, IPayloadContext context) {
            context.enqueueWork(() -> {
                ServerPlayer player = (ServerPlayer) context.player();
                if (player != null && player.getMainHandItem().is(ModItems.UNBOUND_MENU.get())) {
                    ItemStack itemInHand = player.getMainHandItem();
                    Map<Integer, MenuEntry> map = UnboundMenuItem.getEntries(itemInHand);
                    map.remove(message.index);
                    UnboundMenuItem.setEntries(itemInHand, map);
                }
            });
        }
    }

    public record Update(int index, CompoundTag tag) implements ModPacket {
        public static final CustomPacketPayload.Type<Update> TYPE =
                new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("update_unbound_menu_update"));
        public static final StreamCodec<FriendlyByteBuf, Update> STREAM_CODEC = ModPacket.codec(Update::decode);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.index);
            buf.writeNbt(this.tag);
        }

        public static Update decode(FriendlyByteBuf buf) {
            int index = buf.readVarInt();
            CompoundTag tag = buf.readNbt();
            return new Update(index, tag);
        }

        public static void handle(Update message, IPayloadContext context) {
            context.enqueueWork(() -> {
                ServerPlayer player = (ServerPlayer) context.player();
                if (player != null && player.getMainHandItem().is(ModItems.UNBOUND_MENU.get())) {
                    ItemStack itemInHand = player.getMainHandItem();
                    Map<Integer, MenuEntry> map = UnboundMenuItem.getEntries(itemInHand);
                    map.put(message.index, MenuEntry.fromNBT(message.tag));
                    UnboundMenuItem.setEntries(itemInHand, map);
                }
            });
        }
    }
}
