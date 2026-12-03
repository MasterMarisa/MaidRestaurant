package com.mastermarisa.maid_restaurant.maid.behavior.chef;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.collect.ImmutableMap;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.api.CookResult;
import com.mastermarisa.maid_restaurant.core.tree.Progress;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.data.task_data.WorkBlockCache;
import com.mastermarisa.maid_restaurant.init.ModEntities;
import com.mastermarisa.maid_restaurant.init.ModTaskDataKeys;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidTickRateTask;
import com.mastermarisa.maid_restaurant.utils.BlockUsageUtil;
import com.mastermarisa.maid_restaurant.maid.ChefScheduler;
import com.mastermarisa.maid_restaurant.utils.MemoryUtil;
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;

public class MaidExecuteCookStepTask extends MaidTickRateTask {
    private static final int DEFAULT_INTERVAL = 20;

    private final float movementSpeed;
    private final double closeEnoughDistSqr;

    public MaidExecuteCookStepTask(float movementSpeed, double closeEnoughDist) {
        super(ImmutableMap.of(ModEntities.TARGET_POS.get(), MemoryStatus.VALUE_PRESENT));
        this.movementSpeed = movementSpeed;
        this.closeEnoughDistSqr = closeEnoughDist * closeEnoughDist;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        RecipeNode node = ChefScheduler.findNode(level, maid, Progress.EXECUTING);
        if (node == null) return false;

        BlockPos pos = MemoryUtil.getTargetPos(maid);
        if (pos == null) return false;

        if (!BlockUsageUtil.isUsing(level, pos, maid.getUUID())) return false;

        if (Math.abs(maid.getY() - pos.getY()) > PosUtil.VERTICAL_TOLERANCE) return false;

        ICookCapability capability = node.getCapability();
        return capability != null && capability.isValidWorkBlock(level, pos);
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos pos = MemoryUtil.getTargetPos(maid);
        if (pos == null) return;

        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));
        this.ticksRemain = 0;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTimeIn) {
        if (!MemoryUtil.isTarget(maid, TargetType.EXECUTE_COOK_STEP)) return false;
        if (ticksRemain > 0) return true;
        return checkExtraStartConditions(level, maid);
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos pos = MemoryUtil.getTargetPos(maid);
        if (pos == null) {
            doStop(level, maid, gameTime);
            return;
        }

        if (gameTime % 10 == 0) {
            maintainMovement(maid, pos);
        }

        if (!shouldTick(level, maid, gameTime)) return;

        RecipeNode node = ChefScheduler.findNode(level, maid, Progress.EXECUTING);
        if (node == null) return;

        ICookCapability capability = node.getCapability();
        if (capability == null) return;

        CookResult result = capability.cookTick(level, maid, pos, node);
        CheckRateHelper.setRemainingTicks(maid.getUUID(), MaidApproachWorkBlockTask.UID, 5);

        switch (result) {
            case DONE -> {
                node.setProgress(Progress.DONE);
                CheckRateHelper.setRemainingTicks(maid.getUUID(), MaidStoreDishTask.UID, 5);
                doStop(level, maid, gameTime);
            }
            case INTERRUPTED -> {
                CheckRateHelper.setRemainingTicks(maid.getUUID(), MaidGatherMaterialTask.UID, 5);
                doStop(level, maid, gameTime);
            }
            default -> { }
        }
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos pos = MemoryUtil.getTargetPos(maid);
        if (pos != null) {
            BlockUsageUtil.remove(level, pos, maid.getUUID());
        }
        WorkBlockCache cache = maid.getData(ModTaskDataKeys.WORK_BLOCK_CACHE);
        if (cache != null) {
            BlockUsageUtil.remove(level, cache.getPos(), maid.getUUID());
        }
        MemoryUtil.removeTarget(maid);

        RecipeNode node = ChefScheduler.findNode(level, maid, Progress.EXECUTING);
        if (node != null) {
            node.setProgress(Progress.PENDING);
        }
    }

    @Override
    protected boolean timedOut(long gameTime) { return false; }

    @Override
    protected int getInterval(ServerLevel level, EntityMaid maid) {
        RecipeNode node = ChefScheduler.findNode(level, maid, Progress.EXECUTING);
        if (node == null) return DEFAULT_INTERVAL;
        ICookCapability capability = node.getCapability();
        return capability != null ? capability.getTickInterval() : DEFAULT_INTERVAL;
    }

    private void maintainMovement(EntityMaid maid, BlockPos pos) {
        double distHorizontal = PosUtil.distSqrHorizontal(maid, pos);
        if (distHorizontal <= closeEnoughDistSqr) return;

        BlockPos walkPos = MemoryUtil.getWalkTarget(maid);
        if (walkPos == null) return;

        maid.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                new WalkTarget(walkPos, movementSpeed, 0));
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET,
                new BlockPosTracker(pos));
    }
}
