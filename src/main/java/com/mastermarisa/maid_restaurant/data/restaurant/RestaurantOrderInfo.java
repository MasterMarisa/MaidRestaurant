package com.mastermarisa.maid_restaurant.data.restaurant;

import com.mastermarisa.maid_restaurant.uitls.IngredientUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.UUID;

public record RestaurantOrderInfo(UUID id, Ingredient dish, int count, boolean claimed, int targets) {
    private static final String TAG_DISH = "dish";

    /**
     * 1.20.1 wrote {@code Ingredient#toNetwork} straight into the buffer. That pair is gone in 1.21.1, so the dish is
     * sent as its NBT form (the same {@link IngredientUtil} layout the guide item and the recipe tree use). A compound
     * wrapper is used because {@code FriendlyByteBuf#readNbt} only accepts compound tags.
     */
    public static void encode(FriendlyByteBuf buf, RestaurantOrderInfo info) {
        buf.writeUUID(info.id);
        CompoundTag dish = new CompoundTag();
        dish.put(TAG_DISH, IngredientUtil.toTag(info.dish));
        buf.writeNbt(dish);
        buf.writeVarInt(info.count);
        buf.writeBoolean(info.claimed);
        buf.writeVarInt(info.targets);
    }

    public static RestaurantOrderInfo decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        CompoundTag dishTag = buf.readNbt();
        Ingredient dish = dishTag == null
                ? Ingredient.EMPTY
                : IngredientUtil.fromTag(dishTag.getList(TAG_DISH, Tag.TAG_COMPOUND));
        int count = buf.readVarInt();
        boolean claimed = buf.readBoolean();
        int targets = buf.readVarInt();
        return new RestaurantOrderInfo(id, dish, count, claimed, targets);
    }
}
