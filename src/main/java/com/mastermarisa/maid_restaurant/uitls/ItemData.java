package com.mastermarisa.maid_restaurant.uitls;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Access helper for the mod's item attached data.
 * <p>
 * 1.20.1 stored this data in the item's raw NBT tag ({@code ItemStack#getOrCreateTag}). In 1.21.1 raw item tags are
 * gone and arbitrary data lives in a data component, so everything is routed through
 * {@link DataComponents#CUSTOM_DATA}. The payload itself is still the same {@link CompoundTag} the old code used,
 * which keeps every {@code toTag}/{@code fromNBT} helper in the mod unchanged.
 * <p>
 * Components are immutable values: {@link #get(ItemStack)} hands out a detached copy, so callers must write the
 * result back with {@link #save(ItemStack, CompoundTag)} after mutating it. Use {@link #peek(ItemStack)} for
 * read-only access.
 */
public final class ItemData {
    private ItemData() {
    }

    /**
     * @return a detached, mutable copy of the stack's custom data; never {@code null}
     */
    public static CompoundTag get(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /**
     * Read-only view of the stack's custom data. Do not mutate the returned tag.
     *
     * @return the stored tag, or an empty tag when the stack carries none; never {@code null}
     */
    public static CompoundTag peek(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.getUnsafe();
    }

    /**
     * Stores the given tag on the stack. An empty tag removes the component again.
     */
    public static void save(ItemStack stack, CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    public static boolean has(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_DATA);
    }

    /**
     * Copies the custom data of {@code from} onto {@code to}, mirroring the old {@code ItemStack#setTag} copies.
     */
    public static void copy(ItemStack from, ItemStack to) {
        CompoundTag tag = from.get(DataComponents.CUSTOM_DATA) == null ? null : get(from);
        save(to, tag);
    }
}
