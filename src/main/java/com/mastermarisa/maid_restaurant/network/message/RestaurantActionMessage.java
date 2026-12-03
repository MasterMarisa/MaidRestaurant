package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public record RestaurantActionMessage(Action action, @Nullable UUID target, String name) implements ModPacket {
    public static final CustomPacketPayload.Type<RestaurantActionMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("restaurant_action"));
    public static final StreamCodec<FriendlyByteBuf, RestaurantActionMessage> STREAM_CODEC = ModPacket.codec(RestaurantActionMessage::decode);

    public enum Action {
        LIST, CREATE, RENAME, DELETE
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        UUID target = this.target;
        buf.writeEnum(this.action);
        buf.writeBoolean(target != null);
        if (target != null) {
            buf.writeUUID(target);
        }
        buf.writeUtf(this.name);
    }

    public static RestaurantActionMessage decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        UUID target = buf.readBoolean() ? buf.readUUID() : null;
        return new RestaurantActionMessage(action, target, buf.readUtf());
    }

    public static void handle(RestaurantActionMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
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
