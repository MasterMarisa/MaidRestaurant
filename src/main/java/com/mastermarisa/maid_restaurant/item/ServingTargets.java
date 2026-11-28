package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.uitls.CodecUtil;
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
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_TARGETS)) {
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
        stack.getOrCreateTag().put(TAG_TARGETS, listTag);
    }

    public static void remove(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_TARGETS);
        }
    }
}
