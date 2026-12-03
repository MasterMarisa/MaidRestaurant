package com.mastermarisa.maid_restaurant.maid.behavior.waiter;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.maid.WaiterScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public class MaidPickupDishTask extends MaidMoveToTask {
    public static final String UID = "PickupDish";

    private final Map<EntityMaid, BlockPos> pendingSource = new WeakHashMap<>();

    public MaidPickupDishTask(int maxInterval, float movementSpeed, double closeEnoughDist) {
        super(maxInterval, movementSpeed, closeEnoughDist);
    }

    @Override
    public String getUID() { return UID; }

    @Override
    protected TargetType getTargetType() { return TargetType.PICKUP_DISH; }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;
        ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
        if (request == null) return false;

        BlockPos pos = findFirstValid(level, request);
        if (pos == null) return false;
        pendingSource.put(maid, pos);
        return true;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos pos = pendingSource.remove(maid);
        if (pos == null) return;

        ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
        if (request == null) return;

        pruneBefore(request, pos);

        if (isCloseEnough(maid, pos)) {
            take(level, maid, request, pos);
            return;
        }

        walkTo(maid, pos);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        pendingSource.remove(maid);

        BlockPos target = getTargetPos(maid);
        if (target != null && isCloseEnough(maid, target)) {
            ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
            if (request != null) {
                take(level, maid, request, target);
            }
        }

        super.stop(level, maid, gameTime);
    }

    private void take(ServerLevel level, EntityMaid maid, ServingRequest request, BlockPos pos) {
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));
        if (request.sources.isEmpty()) return;

        ServingRequest.Source source = request.getFirstSource();
        if (!source.pos().equals(pos)) return;

        request.removeFirstSource();
        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return;

        maid.swing(InteractionHand.OFF_HAND);
        IItemHandler maidInv = maid.getAvailableInv(false);
        InvUtil.take(level, pos, storage, maidInv, request.dish, source.count());
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 1);
    }

    @Nullable
    private BlockPos findFirstValid(ServerLevel level, ServingRequest request) {
        for (ServingRequest.Source source : request.sources) {
            if (isValidSource(level, request, source)) {
                return source.pos();
            }
        }
        return null;
    }

    private void pruneBefore(ServingRequest request, BlockPos pos) {
        Iterator<ServingRequest.Source> it = request.sources.iterator();
        while (it.hasNext()) {
            ServingRequest.Source source = it.next();
            if (source.pos().equals(pos)) {
                break;
            }
            it.remove();
        }
    }

    private boolean isValidSource(ServerLevel level, ServingRequest request, ServingRequest.Source source) {
        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, source.pos());
        return storage != null && storage.count(level, source.pos(), request.dish) > 0;
    }
}
