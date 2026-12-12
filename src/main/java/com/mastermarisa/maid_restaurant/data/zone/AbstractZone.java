package com.mastermarisa.maid_restaurant.data.zone;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.utils.SerializerRegistry;
import com.mastermarisa.maid_restaurant.utils.TagSerializable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public abstract class AbstractZone implements TagSerializable, Iterable<BlockPos> {
    private ZoneSpace zoneSpace = ZoneSpace.WORLD;

    public abstract boolean contains(BlockPos pos);

    public int size() {
        int size = 0;
        for (BlockPos ignored : this) {
            size++;
        }
        return size;
    }

    public ZoneSpace getZoneSpace() {
        return this.zoneSpace;
    }

    public AbstractZone withSpace(ZoneSpace space) {
        this.zoneSpace = space;
        return this;
    }

    protected void writeSpace(CompoundTag tag) {
        if (this.zoneSpace != ZoneSpace.WORLD) {
            tag.putString(ZoneSpace.TAG_SPACE, this.zoneSpace.tagName());
        }
    }

    protected void readSpace(CompoundTag tag) {
        this.zoneSpace = ZoneSpace.fromTagName(tag.getString(ZoneSpace.TAG_SPACE));
    }

    public static final SerializerRegistry<AbstractZone> REGISTRY = new SerializerRegistry<>();

    public static void registerAll() {
        REGISTRY.register(CUBOID_ZONE, CuboidZone.class, CuboidZone::fromNBT);
        REGISTRY.register(POINTSET_ZONE, PointsetZone.class, PointsetZone::fromNBT);
    }

    public static final ResourceLocation CUBOID_ZONE = MaidRestaurant.modLoc("cuboid_zone");
    public static final ResourceLocation POINTSET_ZONE = MaidRestaurant.modLoc("pointset_zone");
}
