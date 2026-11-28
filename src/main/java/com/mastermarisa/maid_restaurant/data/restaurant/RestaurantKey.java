package com.mastermarisa.maid_restaurant.data.restaurant;

import com.mastermarisa.maid_restaurant.uitls.ClientUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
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
        return fromTag(itemStack.getOrCreateTag().getCompound(TAG_RESTAURANT));
    }

    public static String getOwnerName(ItemStack itemStack) {
        return itemStack.getOrCreateTag().getCompound(TAG_RESTAURANT).getString(TAG_OWNER_NAME);
    }

    public static void set(ItemStack itemStack, RestaurantKey key, String ownerName) {
        CompoundTag tag = key.toTag();
        tag.putString(TAG_OWNER_NAME, ownerName);
        itemStack.getOrCreateTag().put(TAG_RESTAURANT, tag);
    }

    public static void copy(ItemStack from, ItemStack to) {
        CompoundTag tag = from.getTag();
        if (tag == null || !tag.contains(TAG_RESTAURANT)) {
            return;
        }
        to.getOrCreateTag().put(TAG_RESTAURANT, tag.getCompound(TAG_RESTAURANT).copy());
    }

    public static void appendTooltip(ItemStack itemStack, @Nullable Level level, List<Component> tooltip) {
        RestaurantKey restaurant = get(itemStack);
        if (restaurant.isEmpty()) {
            return;
        }
        String text = restaurant.name();
        String ownerName = getOwnerName(itemStack);
        if (!ownerName.isEmpty() && level != null && level.isClientSide()
                && !ClientUtil.isLocalPlayer(restaurant.owner())) {
            text = "%s（%s）".formatted(text, ownerName);
        }
        tooltip.add(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }
}
