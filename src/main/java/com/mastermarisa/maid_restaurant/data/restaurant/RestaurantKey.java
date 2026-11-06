package com.mastermarisa.maid_restaurant.data.restaurant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public record RestaurantKey(UUID owner, String name) {
    private static final String TAG_RESTAURANT_OWNER = "restaurant_owner";
    private static final String TAG_RESTAURANT_NAME = "restaurant_name";
    public static final UUID NO_OWNER = new UUID(0, 0);

    public boolean isEmpty() {
        return this.name.isEmpty();
    }

    public static RestaurantKey get(ItemStack itemStack) {
        CompoundTag tag = itemStack.getOrCreateTag();
        UUID owner = tag.hasUUID(TAG_RESTAURANT_OWNER) ? tag.getUUID(TAG_RESTAURANT_OWNER) : NO_OWNER;
        return new RestaurantKey(owner, tag.getString(TAG_RESTAURANT_NAME));
    }

    public static void set(ItemStack itemStack, RestaurantKey key) {
        CompoundTag tag = itemStack.getOrCreateTag();
        tag.putUUID(TAG_RESTAURANT_OWNER, key.owner());
        tag.putString(TAG_RESTAURANT_NAME, key.name());
    }
}
