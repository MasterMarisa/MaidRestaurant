package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.menu.OrderEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.PortableMenuItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record SendPortableOrdersMessage(RestaurantKey restaurant, List<OrderEntry> orders) {
    public static void encode(SendPortableOrdersMessage message, FriendlyByteBuf buf) {
        buf.writeUUID(message.restaurant.owner());
        buf.writeUtf(message.restaurant.name());
        buf.writeCollection(message.orders.stream().map(OrderEntry::serializeNBT).toList(), FriendlyByteBuf::writeNbt);
    }

    public static SendPortableOrdersMessage decode(FriendlyByteBuf buf) {
        RestaurantKey restaurant = new RestaurantKey(buf.readUUID(), buf.readUtf());
        List<OrderEntry> orders = buf.readList(FriendlyByteBuf::readNbt).stream().map(OrderEntry::fromNBT).toList();
        return new SendPortableOrdersMessage(restaurant, orders);
    }

    public static void handle(SendPortableOrdersMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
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
        context.get().setPacketHandled(true);
    }
}
