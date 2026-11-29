package com.mastermarisa.maid_restaurant.data.task_data;

import com.github.tartaricacid.touhoulittlemaid.api.entity.data.TaskDataKey;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

public class ChefInformation implements INBTSerializable<CompoundTag> {
    private static final String TAG_WORK_ZONE = "work_zone";
    private static final String TAG_STORAGE_ZONE = "storage_zone";
    private static final String TAG_PREP_ZONE = "prep_zone";

    @Nullable
    private AbstractZone workZone;
    @Nullable
    private AbstractZone storageZone;
    @Nullable
    private AbstractZone prepZone;

    public ChefInformation() {}

    public ChefInformation(@Nullable AbstractZone workZone,
                           @Nullable AbstractZone storageZone,
                           @Nullable AbstractZone prepZone) {
        this.workZone = workZone;
        this.storageZone = storageZone;
        this.prepZone = prepZone;
    }

    @Nullable
    public AbstractZone getWorkZone() {
        return workZone;
    }

    @Nullable
    public AbstractZone getStorageZone() {
        return storageZone;
    }

    @Nullable
    public AbstractZone getPrepZone() { return prepZone; }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (workZone != null) {
            tag.put(TAG_WORK_ZONE, AbstractZone.REGISTRY.serialize(workZone));
        }
        if (storageZone != null) {
            tag.put(TAG_STORAGE_ZONE, AbstractZone.REGISTRY.serialize(storageZone));
        }
        if (prepZone != null) {
            tag.put(TAG_PREP_ZONE, AbstractZone.REGISTRY.serialize(prepZone));
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        workZone = readZone(tag, TAG_WORK_ZONE);
        storageZone = readZone(tag, TAG_STORAGE_ZONE);
        prepZone = readZone(tag, TAG_PREP_ZONE);
    }

    @Nullable
    private static AbstractZone readZone(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            return null;
        }
        return AbstractZone.REGISTRY.tryDeserialize(tag.getCompound(key));
    }

    public static ChefInformation fromNBT(CompoundTag tag) {
        ChefInformation info = new ChefInformation();
        info.deserializeNBT(tag);
        return info;
    }

    public static class DataKey implements TaskDataKey<ChefInformation> {
        private static final ResourceLocation KEY = MaidRestaurant.modLoc("chef_info");

        @Override
        public ResourceLocation getKey() { return KEY; }

        @Override
        public CompoundTag writeSaveData(ChefInformation chefInfo) {
            return chefInfo.serializeNBT();
        }

        @Override
        public ChefInformation readSaveData(CompoundTag compoundTag) {
            return ChefInformation.fromNBT(compoundTag);
        }
    }
}
