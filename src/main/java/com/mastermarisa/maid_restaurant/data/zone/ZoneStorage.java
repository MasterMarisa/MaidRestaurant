package com.mastermarisa.maid_restaurant.data.zone;

import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

public final class ZoneStorage {
    private static final String TAG_ZONES = "zones";

    private ZoneStorage() {
    }

    @Nullable
    public static AbstractZone get(ItemStack stack, ZoneSlot slot) {
        CompoundTag tag = ItemData.peek(stack);
        if (!tag.contains(TAG_ZONES, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag zones = tag.getCompound(TAG_ZONES);
        if (!zones.contains(slot.key(), Tag.TAG_COMPOUND)) {
            return null;
        }
        return AbstractZone.REGISTRY.tryDeserialize(zones.getCompound(slot.key()));
    }

    public static void set(ItemStack stack, ZoneSlot slot, @Nullable AbstractZone zone) {
        CompoundTag tag = ItemData.get(stack);
        CompoundTag zones = tag.contains(TAG_ZONES, Tag.TAG_COMPOUND)
                ? tag.getCompound(TAG_ZONES)
                : new CompoundTag();
        if (zone == null) {
            zones.remove(slot.key());
        } else {
            zones.put(slot.key(), AbstractZone.REGISTRY.serialize(zone));
        }
        if (zones.isEmpty()) {
            tag.remove(TAG_ZONES);
        } else {
            tag.put(TAG_ZONES, zones);
        }
        ItemData.save(stack, tag);
    }
}
