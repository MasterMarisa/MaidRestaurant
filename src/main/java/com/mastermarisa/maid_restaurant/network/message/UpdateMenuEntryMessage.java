package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.menu.MenuAccess;
import com.mastermarisa.maid_restaurant.data.menu.MenuData;
import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;

public final class UpdateMenuEntryMessage {
    public static final int MAX_INDEX = 255;
    public static final int MAX_ENTRIES = 256;
    public static final int MAX_NAME_LENGTH = 30;

    private UpdateMenuEntryMessage() {
    }

    public record Remove(int index) implements ModPacket {
        public static final CustomPacketPayload.Type<Remove> TYPE =
                new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("update_menu_entry_remove"));
        public static final StreamCodec<FriendlyByteBuf, Remove> STREAM_CODEC = ModPacket.codec(Remove::decode);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        @Override
        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.index);
        }

        public static Remove decode(FriendlyByteBuf buf) {
            return new Remove(buf.readVarInt());
        }

        public static void handle(Remove message, IPayloadContext context) {
            context.enqueueWork(() -> {
                ServerPlayer player = (ServerPlayer) context.player();
                ItemStack itemInHand = editableMenu(player);
                if (itemInHand.isEmpty() || message.index < 0 || message.index > MAX_INDEX) {
                    return;
                }
                Map<Integer, MenuEntry> map = MenuData.getEntries(itemInHand);
                if (map.remove(message.index) == null) {
                    return;
                }
                MenuData.setEntries(itemInHand, map);
            });
        }
    }

    public record Update(int index, CompoundTag tag) implements ModPacket {
        public static final CustomPacketPayload.Type<Update> TYPE =
                new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("update_menu_entry_update"));
        public static final StreamCodec<FriendlyByteBuf, Update> STREAM_CODEC = ModPacket.codec(Update::decode);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        @Override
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
                ItemStack itemInHand = editableMenu(player);
                if (itemInHand.isEmpty() || message.index < 0 || message.index > MAX_INDEX) {
                    return;
                }
                CompoundTag tag = message.tag;
                if (tag == null || !tag.contains(MenuEntry.TAG_ROOT, Tag.TAG_COMPOUND)) {
                    return;
                }
                String name = tag.getString(MenuEntry.TAG_NAME);
                if (name.length() > MAX_NAME_LENGTH) {
                    tag.putString(MenuEntry.TAG_NAME, name.substring(0, MAX_NAME_LENGTH));
                }
                MenuEntry entry = MenuEntry.fromNBT(tag);
                if (entry.getRoot() == null) {
                    return;
                }
                Map<Integer, MenuEntry> map = MenuData.getEntries(itemInHand);
                if (!map.containsKey(message.index) && map.size() >= MAX_ENTRIES) {
                    return;
                }
                map.put(message.index, entry);
                MenuData.setEntries(itemInHand, map);
            });
        }
    }

    private static ItemStack editableMenu(ServerPlayer player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack itemInHand = player.getMainHandItem();
        if (!MenuAccess.isMenu(itemInHand)) {
            return ItemStack.EMPTY;
        }
        if (!MenuAccess.canEdit(player, itemInHand)) {
            MenuAccess.notifyDenied(player);
            return ItemStack.EMPTY;
        }
        return itemInHand;
    }
}
