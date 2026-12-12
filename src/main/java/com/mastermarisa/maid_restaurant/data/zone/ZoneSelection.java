package com.mastermarisa.maid_restaurant.data.zone;

import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class ZoneSelection {
    private static final String TAG_SELECT = "select";
    private static final String TAG_TARGET = "target";
    private static final String TAG_POINTSET = "pointset";
    private static final String TAG_CORNER = "corner";
    private static final String TAG_POINTS = "points";

    private ZoneSelection() {
    }

    public static boolean isSelecting(ItemStack stack) {
        return selectTag(ItemData.peek(stack)) != null;
    }

    @Nullable
    public static ZoneSlot getTarget(ItemStack stack) {
        CompoundTag select = selectTag(ItemData.peek(stack));
        return select == null || !select.contains(TAG_TARGET, Tag.TAG_STRING)
                ? null
                : ZoneSlot.fromKey(select.getString(TAG_TARGET));
    }

    public static boolean isPointset(ItemStack stack) {
        CompoundTag select = selectTag(ItemData.peek(stack));
        return select != null && select.getBoolean(TAG_POINTSET);
    }

    public static void start(ItemStack stack, ZoneSlot slot, boolean pointset) {
        CompoundTag tag = ItemData.get(stack);
        CompoundTag select = new CompoundTag();
        select.putString(TAG_TARGET, slot.key());
        select.putBoolean(TAG_POINTSET, pointset);
        tag.put(TAG_SELECT, select);
        ItemData.save(stack, tag);
    }

    public static void cancel(ItemStack stack) {
        CompoundTag tag = ItemData.get(stack);
        tag.remove(TAG_SELECT);
        ItemData.save(stack, tag);
    }

    @Nullable
    public static BlockPos getCorner(ItemStack stack) {
        CompoundTag select = selectTag(ItemData.peek(stack));
        if (select == null || !select.contains(TAG_CORNER, Tag.TAG_LONG)) {
            return null;
        }
        return BlockPos.of(select.getLong(TAG_CORNER));
    }

    public static void setCorner(ItemStack stack, BlockPos corner) {
        CompoundTag tag = ItemData.get(stack);
        CompoundTag select = selectTag(tag);
        if (select != null) {
            select.putLong(TAG_CORNER, corner.asLong());
            ItemData.save(stack, tag);
        }
    }

    public static void clearCorner(ItemStack stack) {
        CompoundTag tag = ItemData.get(stack);
        CompoundTag select = selectTag(tag);
        if (select != null) {
            select.remove(TAG_CORNER);
            ItemData.save(stack, tag);
        }
    }

    public static List<BlockPos> getPoints(ItemStack stack) {
        CompoundTag select = selectTag(ItemData.peek(stack));
        if (select == null || !select.contains(TAG_POINTS, Tag.TAG_LONG_ARRAY)) {
            return List.of();
        }
        long[] raw = select.getLongArray(TAG_POINTS);
        List<BlockPos> points = new ArrayList<>(raw.length);
        for (long value : raw) {
            points.add(BlockPos.of(value));
        }
        return points;
    }

    public static boolean togglePoint(ItemStack stack, BlockPos pos) {
        List<BlockPos> points = new ArrayList<>(getPoints(stack));
        boolean added = !points.remove(pos);
        if (added) {
            points.add(pos);
        }
        CompoundTag tag = ItemData.get(stack);
        CompoundTag select = selectTag(tag);
        if (select != null) {
            select.putLongArray(TAG_POINTS, points.stream().mapToLong(BlockPos::asLong).toArray());
            ItemData.save(stack, tag);
        }
        return added;
    }

    @Nullable
    private static CompoundTag selectTag(CompoundTag tag) {
        if (!tag.contains(TAG_SELECT, Tag.TAG_COMPOUND)) {
            return null;
        }
        return tag.getCompound(TAG_SELECT);
    }
}
