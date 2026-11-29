package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public record RestaurantActionMessage(Action action, @Nullable UUID target, String name) {
    public enum Action {
        LIST, CREATE, RENAME, DELETE
    }

    public static void encode(RestaurantActionMessage message, FriendlyByteBuf buf) {
        UUID target = message.target;
        buf.writeEnum(message.action);
        buf.writeBoolean(target != null);
        if (target != null) {
            buf.writeUUID(target);
        }
        buf.writeUtf(message.name);
    }

    public static RestaurantActionMessage decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        UUID target = buf.readBoolean() ? buf.readUUID() : null;
        return new RestaurantActionMessage(action, target, buf.readUtf());
    }

    public static void handle(RestaurantActionMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            RestaurantRegistry registry = RestaurantRegistry.of(player);
            UUID target = message.target;
            switch (message.action) {
                case LIST -> sendList(player, registry, null, RestaurantRegistry.Fail.NONE);
                case CREATE -> {
                    RestaurantRegistry.Result result = registry.create(player.getUUID(), message.name);
                    RestaurantRegistry.Entry created = result.entry();
                    sendList(player, registry,
                            created == null ? null : created.uuid(),
                            result.isSuccess() ? RestaurantRegistry.Fail.NONE : result.fail());
                }
                case RENAME -> {
                    if (target == null) {
                        sendList(player, registry, null, RestaurantRegistry.Fail.NOT_FOUND);
                        return;
                    }
                    RestaurantRegistry.Result result = registry.rename(player.getUUID(), target, message.name);
                    sendList(player, registry, null,
                            result.isSuccess() ? RestaurantRegistry.Fail.NONE : result.fail());
                }
                case DELETE -> {
                    if (target == null) {
                        sendList(player, registry, null, RestaurantRegistry.Fail.NOT_FOUND);
                        return;
                    }
                    RestaurantRegistry.Fail fail = registry.delete(player.getUUID(), target);
                    if (fail == RestaurantRegistry.Fail.NONE) {
                        clearPools(player, target);
                    }
                    sendList(player, registry, null, fail);
                }
            }
        });
        context.get().setPacketHandled(true);
    }

    private static void clearPools(ServerPlayer player, UUID restaurant) {
        for (ServerLevel level : player.server.getAllLevels()) {
            CookingRequestBus.getInstance(level).clear(restaurant);
            ServingRequestBus.getInstance(level).clear(restaurant);
        }
    }

    private static void sendList(ServerPlayer player, RestaurantRegistry registry,
                                 @Nullable UUID created, RestaurantRegistry.Fail fail) {
        List<RestaurantListMessage.Entry> entries = registry.list(player.getUUID()).stream()
                .map(entry -> new RestaurantListMessage.Entry(entry.uuid(), entry.name()))
                .toList();
        NetworkHandler.sendToClientPlayer(
                new RestaurantListMessage(entries, created, RestaurantRegistry.failKey(fail)), player);
    }
}
