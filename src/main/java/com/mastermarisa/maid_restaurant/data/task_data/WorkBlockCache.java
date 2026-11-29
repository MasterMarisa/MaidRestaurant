package com.mastermarisa.maid_restaurant.data.task_data;

import com.mastermarisa.maid_restaurant.utils.TagSerializable;
import com.github.tartaricacid.touhoulittlemaid.api.entity.data.TaskDataKey;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public class WorkBlockCache implements TagSerializable {
    private BlockPos pos;
    private ResourceLocation capabilityID;

    public WorkBlockCache() {}

    public WorkBlockCache(BlockPos pos, ResourceLocation capabilityID) {
        this.pos = pos;
        this.capabilityID = capabilityID;
    }

    public BlockPos getPos() {
        return pos;
    }

    public ResourceLocation getCapabilityID() {
        return capabilityID;
    }

    
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("pos", pos.asLong());
        if (capabilityID != null) {
            tag.putString("capability_id", capabilityID.toString());
        }
        return tag;
    }

    
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("pos")) {
            this.pos = BlockPos.of(tag.getLong("pos"));
        }
        if (tag.contains("capability_id")) {
            this.capabilityID = ResourceLocation.parse(tag.getString("capability_id"));
        }
    }

    public static WorkBlockCache fromNBT(CompoundTag tag) {
        WorkBlockCache cache = new WorkBlockCache();
        cache.deserializeNBT(tag);
        return cache;
    }

    public static class DataKey implements TaskDataKey<WorkBlockCache> {
        private static final ResourceLocation KEY = MaidRestaurant.modLoc("work_block_cache");

        @Override
        public ResourceLocation getKey() { return KEY; }

        @Override
        public CompoundTag writeSaveData(WorkBlockCache cache) {
            return cache.serializeNBT();
        }

        @Override
        public WorkBlockCache readSaveData(CompoundTag compoundTag) {
            return WorkBlockCache.fromNBT(compoundTag);
        }
    }
}
