package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.menu.OrderEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.PortableMenuItem;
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
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SendPortableOrdersMessage(RestaurantKey restaurant, List<OrderEntry> orders) implements ModPacket {
    public static final CustomPacketPayload.Type<SendPortableOrdersMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("send_portable_orders"));
    public static final StreamCodec<FriendlyByteBuf, SendPortableOrdersMessage> STREAM_CODEC = ModPacket.codec(SendPortableOrdersMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.restaurant.owner());
        buf.writeUtf(this.restaurant.name());
        buf.writeCollection(this.orders, (buffer, entry) -> buffer.writeNbt(entry.serializeNBT()));
    }

    public static SendPortableOrdersMessage decode(FriendlyByteBuf buf) {
        RestaurantKey restaurant = new RestaurantKey(buf.readUUID(), buf.readUtf());
        List<OrderEntry> orders = buf.readList(buffer -> OrderEntry.fromNBT(buffer.readNbt()));
        return new SendPortableOrdersMessage(restaurant, orders);
    }

    public static void handle(SendPortableOrdersMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null) {
                ItemStack itemStack = player.getMainHandItem();
                RestaurantKey restaurant = PortableMenuItem.getRestaurantKey(itemStack);
                if (itemStack.is(ModItems.PORTABLE_MENU.get()) && restaurant.equals(message.restaurant)) {
                    ServerLevel level = player.serverLevel();
                    List<ServingRequest.Target> targets = PortableMenuItem.getTargets(itemStack);
                    for (OrderEntry entry : message.orders()) {
                        RecipeNode root = entry.getEntry().getRoot().copy();
                        CookingRequest request = new CookingRequest(root);
                        request.root.applyCount(LevelRecipeLookup.of(level), entry.getCount());
                        if (!targets.isEmpty()) {
                            request.bindRequest(root.getIngredient(), entry.getCount());
                            request.boundRequest.targets = new ArrayList<>(targets);
                        }
                        CookingRequestBus.getInstance(level).enqueue(restaurant, request);
                    }
                    PortableMenuItem.removeTargets(itemStack);
                    MutableComponent component = Component.translatable("message.maid_restaurant.order_success").withStyle(ChatFormatting.GREEN);
                    player.connection.send(new ClientboundSetActionBarTextPacket(component));
                }
            }
        });
    }
}
