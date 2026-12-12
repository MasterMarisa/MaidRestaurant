package com.mastermarisa.maid_restaurant.core.ship;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.phys.Vec3;

public final class SpaceTracker implements PositionTracker {
    private final EntityMaid maid;
    private final BlockPos logical;

    private Vec3 cachedWorldCenter;
    private int cachedTick = Integer.MIN_VALUE;

    public SpaceTracker(EntityMaid maid, BlockPos logical) {
        this.maid = maid;
        this.logical = logical;
    }

    public BlockPos logicalPosition() {
        return this.logical;
    }

    @Override
    public Vec3 currentPosition() {
        int tick = this.maid.tickCount;
        if (this.cachedTick != tick) {
            this.cachedTick = tick;
            this.cachedWorldCenter = Vec3.atCenterOf(SpaceSupport.of(this.maid).toWorld(this.logical));
        }
        return this.cachedWorldCenter;
    }

    @Override
    public BlockPos currentBlockPosition() {
        return this.logical;
    }

    @Override
    public boolean isVisibleBy(LivingEntity entity) {
        return true;
    }

    @Override
    public String toString() {
        return "SpaceTracker[" + this.logical.toShortString() + "]";
    }
}
