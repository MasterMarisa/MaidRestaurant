package com.mastermarisa.maid_restaurant.data.restaurant;

import com.mastermarisa.maid_restaurant.uitls.ItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public record RestaurantKey(UUID owner, String name) {
    private static final String TAG_RESTAURANT = "restaurant";
    private static final String TAG_OWNER = "owner";
    private static final String TAG_OWNER_NAME = "owner_name";
    private static final String TAG_NAME = "name";
    public static final UUID NO_OWNER = new UUID(0, 0);

    public boolean isEmpty() {
        return this.name.isEmpty();
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TAG_OWNER, this.owner);
        tag.putString(TAG_NAME, this.name);
        return tag;
    }

    public static RestaurantKey fromTag(CompoundTag tag) {
        UUID owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : NO_OWNER;
        return new RestaurantKey(owner, tag.getString(TAG_NAME));
    }

    public static RestaurantKey get(ItemStack itemStack) {
        return fromTag(ItemData.peek(itemStack).getCompound(TAG_RESTAURANT));
    }

    public static String getOwnerName(ItemStack itemStack) {
        return ItemData.peek(itemStack).getCompound(TAG_RESTAURANT).getString(TAG_OWNER_NAME);
    }

    public static void set(ItemStack itemStack, RestaurantKey key, String ownerName) {
        CompoundTag restaurant = key.toTag();
        restaurant.putString(TAG_OWNER_NAME, ownerName);

        CompoundTag tag = ItemData.get(itemStack);
        tag.put(TAG_RESTAURANT, restaurant);
        ItemData.save(itemStack, tag);
    }

    public static void copy(ItemStack from, ItemStack to) {
        CompoundTag tag = ItemData.peek(from);
        if (!tag.contains(TAG_RESTAURANT)) {
            return;
        }
        CompoundTag target = ItemData.get(to);
        target.put(TAG_RESTAURANT, tag.getCompound(TAG_RESTAURANT).copy());
        ItemData.save(to, target);
    }
}
