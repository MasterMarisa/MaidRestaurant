package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.item.BellMenuItem;
import com.mastermarisa.maid_restaurant.item.MenuKind;
import com.mastermarisa.maid_restaurant.item.ServingTargets;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.menu.MenuData;
import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.data.menu.OrderEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SubmitOrdersMessage(MenuKind kind, RestaurantKey restaurant, List<Order> orders) implements ModPacket {
    public static final CustomPacketPayload.Type<SubmitOrdersMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("submit_orders"));
    public static final StreamCodec<FriendlyByteBuf, SubmitOrdersMessage> STREAM_CODEC = ModPacket.codec(SubmitOrdersMessage::decode);

    private static final int MAX_ORDER_COUNT = 7;
    private static final int MAX_COUNT = 64;

    public record Order(int slot, int count) {
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(this.kind);
        buf.writeUUID(this.restaurant.uuid());
        buf.writeUtf(this.restaurant.name());
        buf.writeCollection(this.orders, (buffer, order) -> {
            buffer.writeVarInt(order.slot());
            buffer.writeVarInt(order.count());
        });
    }

    public static SubmitOrdersMessage decode(FriendlyByteBuf buf) {
        MenuKind kind = buf.readEnum(MenuKind.class);
        RestaurantKey restaurant = new RestaurantKey(buf.readUUID(), buf.readUtf());
        List<Order> orders = buf.readList(buffer -> new Order(buffer.readVarInt(), buffer.readVarInt()));
        return new SubmitOrdersMessage(kind, restaurant, orders);
    }

    public static void handle(SubmitOrdersMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) {
                return;
            }

            ItemStack itemStack = player.getMainHandItem();
            if (MenuKind.of(itemStack) != message.kind()) {
                return;
            }
            RestaurantKey restaurant = RestaurantKey.get(itemStack);
            if (restaurant.isEmpty() || !restaurant.uuid().equals(message.restaurant().uuid())) {
                return;
            }
            RestaurantRegistry.of(player).syncDisplay(itemStack);

            List<OrderEntry> accepted = resolve(MenuData.getEntries(itemStack), message.orders());
            if (accepted.isEmpty()) {
                return;
            }

            if (message.kind() == MenuKind.BELL) {
                BellMenuItem.setOrderEntries(itemStack, accepted);
                return;
            }

            ServerLevel level = player.serverLevel();
            List<ServingRequest.Target> targets = ServingTargets.get(itemStack);
            for (OrderEntry order : accepted) {
                RecipeNode root = order.getEntry().getRoot().copy();
                CookingRequest request = new CookingRequest(root);
                request.root.applyCount(LevelRecipeLookup.of(level), order.getCount());
                if (!targets.isEmpty()) {
                    request.bindRequest(root.getIngredient(), order.getCount());
                    if (request.boundRequest != null) {
                        request.boundRequest.targets = new ArrayList<>(targets);
                    }
                }
                CookingRequestBus.getInstance(level).enqueue(restaurant.uuid(), request, level.getGameTime());
            }
            ServingTargets.remove(itemStack);
            MutableComponent component = Component.translatable("message.maid_restaurant.order_success")
                    .withStyle(ChatFormatting.GREEN);
            player.connection.send(new ClientboundSetActionBarTextPacket(component));
        });
    }

    private static List<OrderEntry> resolve(Map<Integer, MenuEntry> menu, List<Order> orders) {
        List<OrderEntry> accepted = new ArrayList<>();
        for (Order order : orders) {
            if (accepted.size() >= MAX_ORDER_COUNT) {
                break;
            }
            MenuEntry entry = menu.get(order.slot());
            if (entry == null || entry.getRoot() == null) {
                continue;
            }
            accepted.add(new OrderEntry(Mth.clamp(order.count(), 1, MAX_COUNT), entry));
        }
        return accepted;
    }
}
