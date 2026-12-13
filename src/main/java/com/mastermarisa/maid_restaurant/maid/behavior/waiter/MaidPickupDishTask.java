package com.mastermarisa.maid_restaurant.maid.behavior.waiter;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.IMaidStorage.Extraction;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.maid.WaiterScheduler;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

public class MaidPickupDishTask extends MaidMoveToTask {
    public static final String UID = "PickupDish";

    // TaskWaiter 为每名女仆创建独立行为。一次行程只结算一个来源。
    private ServingRequest request;
    private ServingRequest.Source source;
    private IMaidStorage storage;
    private Extraction extraction;
    private long readySince;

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
        if (request == null || request.carried() > 0) return false;
        int delay = request.retryDelay(level.getGameTime());
        if (delay > 0) {
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, delay - 1);
            return false;
        }

        source = findSource(level, request);
        if (source == null) {
            WaiterScheduler.retry(level, maid, request);
            return false;
        }
        this.request = request;
        return true;
    }

    @Nullable
    private ServingRequest.Source findSource(ServerLevel level, ServingRequest request) {
        int size = request.sources.size();
        for (int i = 0; i < size; i++) {
            var candidate = request.sources.get((request.retryOffset() + i) % size);
            if (!level.hasChunkAt(candidate.pos())) continue;
            IMaidStorage handler = MaidStorageRegistry.tryGetAt(level, candidate.pos());
            if (handler != null && handler.count(level, candidate.pos(), request.dish) > 0) return candidate;
        }
        return null;
    }

    // 先模拟入包，避免背包已满时仍向异步仓储下单。
    private int pickupAmount(EntityMaid maid) {
        var inventory = maid.getAvailableInv(false);
        int capacity = 0;
        for (ItemStack sample : request.dish.getItems()) {
            if (sample.isEmpty()) continue;
            int amount = source.count();
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inventory, sample.copyWithCount(amount), true);
            capacity = Math.max(capacity, amount - rest.getCount());
            if (capacity == source.count()) break;
        }
        return capacity;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        walkTo(maid, source.pos());
        readySince = -1;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        return WaiterScheduler.isCurrent(level, maid, request);
    }

    @Override
    protected boolean timedOut(long gameTime) {
        if (extraction == null) return super.timedOut(gameTime);
        // 仓储自行管理异步等待。包裹到达后仍需限制寻路时间。
        return readySince >= 0 && gameTime - readySince >= 1200;
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        if (extraction == null) {
            if (!isCloseEnough(maid, source.pos())) {
                super.tick(level, maid, gameTime);
                return;
            }
            storage = MaidStorageRegistry.tryGetAt(level, source.pos());
            int amount = pickupAmount(maid);
            if (storage != null && amount > 0) {
                extraction = storage.beginExtract(level, source.pos(), request.dish, amount);
            }
            if (extraction == null) {
                doStop(level, maid, gameTime);
                return;
            }
        }

        if (readySince < 0) {
            Extraction.Status status = extraction.tick(level, maid);
            if (status == Extraction.Status.FAILED) {
                doStop(level, maid, gameTime);
                return;
            }
            if (status == Extraction.Status.DONE) readySince = gameTime;
        }

        BlockPos pickup = extraction.pickupPos();
        if (pickup != null && !isCloseEnough(maid, pickup)) {
            if (gameTime % 10 == 0 || !pickup.equals(getTargetPos(maid))) {
                walkTo(maid, PosUtil.findSafeWalkPos(level, maid, pickup), pickup);
            }
            super.tick(level, maid, gameTime);
            return;
        }
        if (readySince < 0) return;

        int inserted = InvUtil.insertExtracted(level, source.pos(), storage, maid.getAvailableInv(false),
                extraction.result(), source.count());
        extraction = null; // 余量已经由 insertExtracted 处理，不能再次 cancel
        if (inserted > 0) {
            WaiterScheduler.update(level, maid, request, current -> current.pickedUp(source, inserted, maid.getUUID()));
            maid.swing(InteractionHand.MAIN_HAND);
            CheckRateHelper.setRemainingTicks(maid.getUUID(), MaidServeDishTask.UID, 1);
            request = null;
        }
        doStop(level, maid, gameTime);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        if (extraction != null) extraction.cancel(level);
        if (request != null) WaiterScheduler.retry(level, maid, request);
        extraction = null;
        storage = null;
        source = null;
        request = null;
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 1);
        super.stop(level, maid, gameTime);
    }
}
