package com.mastermarisa.maid_restaurant.core.ship;

import com.mastermarisa.maid_restaurant.data.zone.ZoneSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class WorldSpaceContext implements SpaceContext {
    private final Entity entity;

    private WorldSpaceContext(Entity entity) {
        this.entity = entity;
    }

    public static WorldSpaceContext of(Entity entity) {
        return new WorldSpaceContext(entity);
    }

    @Override
    public boolean onShip() {
        return false;
    }

    @Override
    public Vec3 positionIn(BlockPos pos) {
        return this.entity.position();
    }

    @Override
    public BlockPos toWorld(BlockPos pos) {
        return pos;
    }

    @Override
    public boolean accepts(BlockPos pos, ZoneSpace space) {
        return true;
    }

    @Override
    public BlockPos blockPosIn(ZoneSpace space) {
        return this.entity.blockPosition();
    }

    @Override
    public String describe() {
        return "world";
    }
}
