package com.mastermarisa.maid_restaurant.data.restaurant;

import com.mastermarisa.maid_restaurant.client.event.ClientRestaurantList;
import com.mastermarisa.maid_restaurant.utils.ClientUtil;
import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public record RestaurantKey(UUID uuid, String name) {
    private static final String TAG_RESTAURANT = "restaurant";
    private static final String TAG_UUID = "uuid";
    private static final String TAG_NAME = "name";
    private static final String TAG_OWNER = "owner";
    private static final String TAG_OWNER_NAME = "owner_name";
    public static final UUID NONE = new UUID(0, 0);
    public static final RestaurantKey EMPTY = new RestaurantKey(NONE, "");

    public boolean isEmpty() {
        return this.uuid.equals(NONE);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TAG_UUID, this.uuid);
        tag.putString(TAG_NAME, this.name);
        return tag;
    }

    public static RestaurantKey fromTag(CompoundTag tag) {
        if (!tag.hasUUID(TAG_UUID)) {
            return EMPTY;
        }
        return new RestaurantKey(tag.getUUID(TAG_UUID), tag.getString(TAG_NAME));
    }

    public static RestaurantKey get(ItemStack itemStack) {
        return fromTag(ItemData.peek(itemStack).getCompound(TAG_RESTAURANT));
    }

    @Nullable
    public static UUID getOwner(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack).getCompound(TAG_RESTAURANT);
        if (!tag.hasUUID(TAG_OWNER)) {
            return null;
        }
        UUID owner = tag.getUUID(TAG_OWNER);
        return owner.equals(NONE) ? null : owner;
    }

    public static String getOwnerName(ItemStack itemStack) {
        return ItemData.peek(itemStack).getCompound(TAG_RESTAURANT).getString(TAG_OWNER_NAME);
    }

    public static void set(ItemStack itemStack, RestaurantKey key, @Nullable UUID owner, String ownerName) {
        CompoundTag restaurant = key.toTag();
        if (owner != null && !owner.equals(NONE)) {
            restaurant.putUUID(TAG_OWNER, owner);
        }
        restaurant.putString(TAG_OWNER_NAME, ownerName);

        CompoundTag tag = ItemData.get(itemStack);
        tag.put(TAG_RESTAURANT, restaurant);
        ItemData.save(itemStack, tag);
    }

    public static void clear(ItemStack itemStack) {
        CompoundTag tag = ItemData.get(itemStack);
        if (!tag.contains(TAG_RESTAURANT)) {
            return;
        }
        tag.remove(TAG_RESTAURANT);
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

    public static void appendTooltip(ItemStack itemStack, @Nullable Level level, List<Component> tooltip) {
        RestaurantKey restaurant = get(itemStack);
        if (restaurant.isEmpty()) {
            return;
        }
        tooltip.add(nameComponent(itemStack, restaurant, level));
    }

    public static void appendTooltipIfBound(ItemStack itemStack, @Nullable Level level, List<Component> tooltip) {
        RestaurantKey restaurant = get(itemStack);
        if (restaurant.isEmpty() || isDeleted(itemStack, level)) {
            return;
        }
        tooltip.add(nameComponent(itemStack, restaurant, level));
    }

    private static Component nameComponent(ItemStack itemStack, RestaurantKey restaurant, @Nullable Level level) {
        String text = restaurant.name();
        if (level != null && level.isClientSide()) {
            String live = ClientRestaurantList.nameOf(restaurant.uuid());
            if (live != null) {
                text = live;
            }
        }
        String ownerName = getOwnerName(itemStack);
        UUID owner = getOwner(itemStack);
        if (!ownerName.isEmpty() && owner != null && level != null && level.isClientSide()
                && !ClientUtil.isLocalPlayer(owner)) {
            text = "%s（%s）".formatted(text, ownerName);
        }
        return Component.literal(text).withStyle(ChatFormatting.GRAY);
    }

    private static boolean isDeleted(ItemStack itemStack, @Nullable Level level) {
        if (level == null || !level.isClientSide() || !ClientRestaurantList.received()) {
            return false;
        }
        RestaurantKey restaurant = get(itemStack);
        if (ClientRestaurantList.nameOf(restaurant.uuid()) != null) {
            return false;
        }
        if (ClientRestaurantList.isRemoved(restaurant.uuid())) {
            return true;
        }
        UUID owner = getOwner(itemStack);
        return owner != null && ClientUtil.isLocalPlayer(owner);
    }
}
