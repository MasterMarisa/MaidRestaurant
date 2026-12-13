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

import java.util.Iterator;

public class MaidServeDishTask extends MaidMoveToTask {
    public static final String UID = "ServeDish";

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
        if (request == null) return false;

        return request.sources.isEmpty();
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
        if (request == null || !request.sources.isEmpty()) return;

        if (!hasDishToServe(maid, request)) {
            WaiterScheduler.submitRequest(level, maid);
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
            return;
        }

        ServingRequest.Target target = findValidTarget(level, request);
        if (target == null) {
            WaiterScheduler.submitRequest(level, maid);
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
            return;
        }

        BlockPos pos = target.pos();
        if (isCloseEnough(maid, pos)) {
            serveTarget(level, maid, request, target);
        } else {
            walkTo(maid, pos);
        }
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos pos = getTargetPos(maid);
        if (pos != null && isCloseEnough(maid, pos)) {
            ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
            if (request != null && request.sources.isEmpty()) {
                ServingRequest.Target target = findTargetAt(request, pos);
                if (target != null) {
                    serveTarget(level, maid, request, target);
                }
            }
        }

        super.stop(level, maid, gameTime);
    }

    private void serveTarget(ServerLevel level, EntityMaid maid, ServingRequest request, ServingRequest.Target target) {
        BlockPos pos = target.pos();
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));

        ItemStack dish = firstItem(request.dish);
        int wanted = Math.min(request.count, InvUtil.count(maid.getAvailableInv(false), request.dish));
        IServeBehavior behavior = ServeBehaviorRegistry.find(level, pos, dish);
        int served = (behavior == null || wanted <= 0)
                ? 0
                : behavior.serve(level, maid, pos, request.dish, wanted);

        if (served > 0) {
            request.count -= served;
        }
        if (served < wanted) {
            request.targets.remove(target);
        }

        if (request.count <= 0 || request.targets.isEmpty()) {
            WaiterScheduler.submitRequest(level, maid);
        }
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
    }

    private boolean hasDishToServe(EntityMaid maid, ServingRequest request) {
        return request.count > 0
                && !request.targets.isEmpty()
                && !request.dish.isEmpty()
                && InvUtil.count(maid.getAvailableInv(false), request.dish) > 0;
    }

    @Nullable
    private ServingRequest.Target findValidTarget(ServerLevel level, ServingRequest request) {
        ItemStack dish = firstItem(request.dish);
        Iterator<ServingRequest.Target> it = request.targets.iterator();
        while (it.hasNext()) {
            ServingRequest.Target target = it.next();
            if (ServeBehaviorRegistry.find(level, target.pos(), dish) == null) {
                it.remove();
                continue;
            }
            return target;
        }
        return null;
    }

    @Nullable
    private static ServingRequest.Target findTargetAt(ServingRequest request, BlockPos pos) {
        for (ServingRequest.Target target : request.targets) {
            if (target.pos().equals(pos)) {
                return target;
            }
        }
        return null;
    }

    private static ItemStack firstItem(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0];
    }
}
