package com.mastermarisa.maid_restaurant.maid.behavior.base;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.collect.ImmutableMap;
import com.mastermarisa.maid_restaurant.init.ModEntities;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.utils.MemoryUtil;
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class MaidMoveToTask extends MaidCheckRateTask {
    private static final int WALK_REMIND_INTERVAL = 10;

    protected final float movementSpeed;
    protected final double closeEnoughDistSqr;

    protected MaidMoveToTask(int maxInterval, float movementSpeed, double closeEnoughDist) {
        this(maxInterval, movementSpeed, closeEnoughDist, 60);
    }

    protected MaidMoveToTask(int maxInterval, float movementSpeed, double closeEnoughDist, int duration) {
        super(ImmutableMap.of(ModEntities.TARGET_POS.get(), MemoryStatus.VALUE_ABSENT), maxInterval, duration);
        this.movementSpeed = movementSpeed;
        this.closeEnoughDistSqr = closeEnoughDist * closeEnoughDist;
    }

    protected abstract TargetType getTargetType();

    protected boolean shouldClearTarget(EntityMaid maid) {
        return true;
    }

    protected void walkTo(EntityMaid maid, BlockPos target) {
        walkTo(maid, target, target);
    }

    protected void walkTo(EntityMaid maid, BlockPos walkPos, BlockPos lookPos) {
        MemoryUtil.setTarget(maid, new BlockPosTracker(lookPos), getTargetType());
        MemoryUtil.setWalkAndLookTargetMemories(maid, walkPos, lookPos, movementSpeed, 0);
    }

    protected boolean isCloseEnough(EntityMaid maid, BlockPos pos) {
        return PosUtil.isCloseEnough(maid, pos, closeEnoughDistSqr);
    }

    @Nullable
    protected BlockPos getTargetPos(EntityMaid maid) {
        return MemoryUtil.getTargetPos(maid);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        if (!MemoryUtil.isTarget(maid, getTargetType())) {
            return false;
        }
        BlockPos target = getTargetPos(maid);
        return target != null && !isCloseEnough(maid, target);
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        if (gameTime % WALK_REMIND_INTERVAL != 0) {
            return;
        }
        BlockPos pos = MemoryUtil.getWalkTarget(maid);
        if (pos != null) {
            MemoryUtil.setIfAbsent(maid, MemoryModuleType.WALK_TARGET, new WalkTarget(pos, movementSpeed, 0));
        }
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        if (shouldClearTarget(maid) && MemoryUtil.isTarget(maid, getTargetType())) {
            MemoryUtil.removeTarget(maid);
        }
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        maid.setDeltaMovement(Vec3.ZERO);
    }
}
