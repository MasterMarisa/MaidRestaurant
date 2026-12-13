package com.mastermarisa.maid_restaurant.maid.behavior.waiter;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.maid.WaiterScheduler;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

public class MaidServeDishTask extends MaidMoveToTask {
    public static final String UID = "ServeDish";

    private ServingRequest request;
    private ServingRequest.Target target;

    public MaidServeDishTask(int maxInterval, float movementSpeed, double closeEnoughDist) {
        super(maxInterval, movementSpeed, closeEnoughDist);
    }

    @Override
    public String getUID() { return UID; }

    @Override
    protected TargetType getTargetType() { return TargetType.SERVE_DISH; }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;

        ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
        if (request == null || request.carried() == 0) return false;
        int delay = request.retryDelay(level.getGameTime());
        if (delay > 0) {
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, delay - 1);
            return false;
        }
        if (!request.canDeliver(maid.getUUID()) || InvUtil.count(maid.getAvailableInv(false), request.dish) == 0) {
            WaiterScheduler.retry(level, maid, request);
            return false;
        }
        target = findValidTarget(level, request);
        if (target == null) {
            WaiterScheduler.retry(level, maid, request);
            return false;
        }
        this.request = request;
        return true;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        if (isCloseEnough(maid, target.pos())) {
            deliver(level, maid);
        } else {
            walkTo(maid, target.pos());
        }
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        if (request != null && WaiterScheduler.isCurrent(level, maid, request)) {
            if (isCloseEnough(maid, target.pos())) deliver(level, maid);
            else WaiterScheduler.retry(level, maid, request);
        }
        request = null;
        target = null;
        super.stop(level, maid, gameTime);
    }

    private void deliver(ServerLevel level, EntityMaid maid) {
        BlockPos pos = target.pos();
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));
        int wanted = Math.min(request.carried(), InvUtil.count(maid.getAvailableInv(false), request.dish));
        IServeBehavior behavior = ServeBehaviorRegistry.find(level, pos, firstItem(request.dish));
        int served = behavior == null || wanted <= 0 ? 0 : behavior.serve(level, maid, pos, request.dish, wanted);
        if (served > 0) {
            WaiterScheduler.delivered(level, maid, request, served);
            CheckRateHelper.setRemainingTicks(maid.getUUID(), MaidPickupDishTask.UID, 1);
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
        } else {
            WaiterScheduler.retry(level, maid, request);
        }
        request = null;
    }

    @Nullable
    private ServingRequest.Target findValidTarget(ServerLevel level, ServingRequest request) {
        ItemStack dish = firstItem(request.dish);
        int size = request.targets.size();
        for (int i = 0; i < size; i++) {
            var candidate = request.targets.get((request.retryOffset() + i) % size);
            if (!level.hasChunkAt(candidate.pos())) continue;
            if (ServeBehaviorRegistry.find(level, candidate.pos(), dish) != null) return candidate;
        }
        return null;
    }

    private static ItemStack firstItem(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0];
    }
}
