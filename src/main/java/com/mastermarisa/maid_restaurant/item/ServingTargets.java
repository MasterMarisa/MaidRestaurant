package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.utils.CodecUtil;
import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class ServingTargets {
    private static final String TAG_TARGETS = "targets";

    private ServingTargets() {
    }

    public static List<ServingRequest.Target> get(ItemStack stack) {
        List<ServingRequest.Target> targets = new ArrayList<>();
        CompoundTag tag = ItemData.peek(stack);
        if (!tag.contains(TAG_TARGETS)) {
            return targets;
        }
        ListTag listTag = tag.getList(TAG_TARGETS, Tag.TAG_COMPOUND);
        for (int i = 0; i < listTag.size(); i++) {
            targets.add(CodecUtil.deserialize(listTag.getCompound(i), ServingRequest.Target.CODEC));
        }
        return targets;
    }

    public static void set(ItemStack stack, List<ServingRequest.Target> targets) {
        ListTag listTag = new ListTag();
        for (ServingRequest.Target target : targets) {
            listTag.add(CodecUtil.serialize(target, ServingRequest.Target.CODEC));
        }
        CompoundTag tag = ItemData.get(stack);
        tag.put(TAG_TARGETS, listTag);
        ItemData.save(stack, tag);
    }

    public static void remove(ItemStack stack) {
        CompoundTag tag = ItemData.get(stack);
        if (tag.contains(TAG_TARGETS)) {
            tag.remove(TAG_TARGETS);
            ItemData.save(stack, tag);
        }
    }
}
