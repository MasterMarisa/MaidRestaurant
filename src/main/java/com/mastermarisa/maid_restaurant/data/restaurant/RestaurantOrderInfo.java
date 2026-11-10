package com.mastermarisa.maid_restaurant.data.restaurant;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.UUID;

public record RestaurantOrderInfo(UUID id, Ingredient dish, int count, boolean claimed, int targets) {
    public static void encode(FriendlyByteBuf buf, RestaurantOrderInfo info) {
        buf.writeUUID(info.id);
        info.dish.toNetwork(buf);
        buf.writeVarInt(info.count);
        buf.writeBoolean(info.claimed);
        buf.writeVarInt(info.targets);
    }

    public static RestaurantOrderInfo decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        Ingredient dish = Ingredient.fromNetwork(buf);
        int count = buf.readVarInt();
        boolean claimed = buf.readBoolean();
        int targets = buf.readVarInt();
        return new RestaurantOrderInfo(id, dish, count, claimed, targets);
    }
}
