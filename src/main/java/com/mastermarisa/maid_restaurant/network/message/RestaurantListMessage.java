package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.event.ClientRestaurantList;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public record RestaurantListMessage(List<Entry> entries, @Nullable UUID created, String error) implements ModPacket {
    public static final CustomPacketPayload.Type<RestaurantListMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("restaurant_list"));
    public static final StreamCodec<FriendlyByteBuf, RestaurantListMessage> STREAM_CODEC = ModPacket.codec(RestaurantListMessage::decode);

    public record Entry(UUID uuid, String name) {
        public static void encode(FriendlyByteBuf buf, Entry entry) {
            buf.writeUUID(entry.uuid);
            buf.writeUtf(entry.name);
        }

        public static Entry decode(FriendlyByteBuf buf) {
            return new Entry(buf.readUUID(), buf.readUtf());
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        UUID created = this.created;
        buf.writeCollection(this.entries, Entry::encode);
        buf.writeBoolean(created != null);
        if (created != null) {
            buf.writeUUID(created);
        }
        buf.writeUtf(this.error);
    }

    public static RestaurantListMessage decode(FriendlyByteBuf buf) {
        List<Entry> entries = buf.readList(Entry::decode);
        UUID created = buf.readBoolean() ? buf.readUUID() : null;
        return new RestaurantListMessage(entries, created, buf.readUtf());
    }

    public static void handle(RestaurantListMessage message, IPayloadContext context) {
        context.enqueueWork(() -> ClientRestaurantList.accept(message));
    }
}
