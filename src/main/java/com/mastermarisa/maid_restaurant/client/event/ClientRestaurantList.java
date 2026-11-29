package com.mastermarisa.maid_restaurant.client.event;

import com.mastermarisa.maid_restaurant.network.message.RestaurantListMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public final class ClientRestaurantList {
    private static List<RestaurantListMessage.Entry> entries = List.of();
    private static final Set<UUID> removed = new HashSet<>();
    private static int version;
    private static boolean received;
    @Nullable
    private static UUID created;

    private ClientRestaurantList() {
    }

    public static void accept(RestaurantListMessage message) {
        List<RestaurantListMessage.Entry> next = List.copyOf(message.entries());
        for (RestaurantListMessage.Entry previous : entries) {
            if (!contains(next, previous.uuid())) {
                removed.add(previous.uuid());
            }
        }
        entries = next;
        created = message.created();
        received = true;
        version++;
        if (!message.error().isEmpty()) {
            Minecraft.getInstance().gui.setOverlayMessage(Component.translatable(message.error()), false);
        }
    }

    public static List<RestaurantListMessage.Entry> entries() {
        return entries;
    }

    public static int version() {
        return version;
    }

    @Nullable
    public static UUID takeCreated() {
        UUID result = created;
        created = null;
        return result;
    }

    @Nullable
    public static String nameOf(UUID uuid) {
        for (RestaurantListMessage.Entry entry : entries) {
            if (entry.uuid().equals(uuid)) {
                return entry.name();
            }
        }
        return null;
    }

    public static boolean isRemoved(UUID uuid) {
        return removed.contains(uuid);
    }

    public static boolean received() {
        return received;
    }

    public static void clear() {
        entries = List.of();
        removed.clear();
        created = null;
        received = false;
        version++;
    }

    private static boolean contains(List<RestaurantListMessage.Entry> entries, UUID uuid) {
        for (RestaurantListMessage.Entry entry : entries) {
            if (entry.uuid().equals(uuid)) {
                return true;
            }
        }
        return false;
    }
}
