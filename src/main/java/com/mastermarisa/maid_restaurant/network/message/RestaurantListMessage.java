package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.client.event.ClientRestaurantList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public record RestaurantListMessage(List<Entry> entries, @Nullable UUID created, String error) {
    public record Entry(UUID uuid, String name) {
        public static void encode(FriendlyByteBuf buf, Entry entry) {
            buf.writeUUID(entry.uuid);
            buf.writeUtf(entry.name);
        }

        public static Entry decode(FriendlyByteBuf buf) {
            return new Entry(buf.readUUID(), buf.readUtf());
        }
    }

    public static void encode(RestaurantListMessage message, FriendlyByteBuf buf) {
        UUID created = message.created;
        buf.writeCollection(message.entries, Entry::encode);
        buf.writeBoolean(created != null);
        if (created != null) {
            buf.writeUUID(created);
        }
        buf.writeUtf(message.error);
    }

    public static RestaurantListMessage decode(FriendlyByteBuf buf) {
        List<Entry> entries = buf.readList(Entry::decode);
        UUID created = buf.readBoolean() ? buf.readUUID() : null;
        return new RestaurantListMessage(entries, created, buf.readUtf());
    }

    public static void handle(RestaurantListMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientRestaurantList.accept(message)));
        context.get().setPacketHandled(true);
    }
}
