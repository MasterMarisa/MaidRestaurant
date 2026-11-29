package com.mastermarisa.maid_restaurant.data.zone;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.utils.SerializerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.INBTSerializable;

public abstract class AbstractZone implements Iterable<BlockPos>, INBTSerializable<CompoundTag> {
    public abstract boolean contains(BlockPos pos);

    public int size() {
        int size = 0;
        for (BlockPos ignored : this) {
            size++;
        }
        return size;
    }

    public static final SerializerRegistry<AbstractZone> REGISTRY = new SerializerRegistry<>();

    public static void registerAll() {
        REGISTRY.register(CUBOID_ZONE, CuboidZone.class, CuboidZone::fromNBT);
        REGISTRY.register(POINTSET_ZONE, PointsetZone.class, PointsetZone::fromNBT);
        REGISTRY.register(COMBINED_ZONE_WRAPPER, CombinedZoneWrapper.class, CombinedZoneWrapper::fromNBT);
    }

    public static final ResourceLocation CUBOID_ZONE = MaidRestaurant.modLoc("cuboid_zone");
    public static final ResourceLocation POINTSET_ZONE = MaidRestaurant.modLoc("pointset_zone");
    public static final ResourceLocation COMBINED_ZONE_WRAPPER = MaidRestaurant.modLoc("combined_zone_wrapper");
}
