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
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public class MaidPickupDishTask extends MaidMoveToTask {
    public static final String UID = "PickupDish";

    private final Map<EntityMaid, BlockPos> pendingSource = new WeakHashMap<>();
    private final Map<EntityMaid, Extraction> extractions = new WeakHashMap<>();
    private final Map<EntityMaid, IMaidStorage> extractionStorages = new WeakHashMap<>();
    private final Map<EntityMaid, ServingRequest.Source> extractionSources = new WeakHashMap<>();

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
        BlockPos pos = pendingSource.get(maid);
        if (pos == null) return;

        ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
        if (request == null || request.sources.isEmpty()) {
            pendingSource.remove(maid);
            return;
        }

        pruneBefore(request, pos);
        walkTo(maid, pos);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        if (extractions.containsKey(maid) || pendingSource.containsKey(maid)) {
            return true;
        }
        return super.canStillUse(level, maid, gameTime);
    }

    @Override
    protected boolean timedOut(long gameTime) {
        return extractions.isEmpty() && super.timedOut(gameTime);
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        Extraction extraction = extractions.get(maid);
        if (extraction == null) {
            BlockPos target = pendingSource.get(maid);
            if (target == null) {
                doStop(level, maid, gameTime);
                return;
            }
            if (!isCloseEnough(maid, target)) {
                super.tick(level, maid, gameTime);
                return;
            }

            ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
            if (request == null || request.sources.isEmpty()) {
                doStop(level, maid, gameTime);
                return;
            }

            ServingRequest.Source source = findSource(request, target);
            if (source == null) {
                doStop(level, maid, gameTime);
                return;
            }

            int index = request.sources.indexOf(source);
            if (index < 0) {
                doStop(level, maid, gameTime);
                return;
            }
            request.sources.remove(index);
            extractionSources.put(maid, source);

            IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, target);
            if (storage == null) {
                doStop(level, maid, gameTime);
                return;
            }

            extraction = storage.beginExtract(level, target, request.dish, source.count());
            if (extraction == null) {
                doStop(level, maid, gameTime);
                return;
            }

            extractions.put(maid, extraction);
            extractionStorages.put(maid, storage);

            BlockPos pickup = extraction.pickupPos();
            if (pickup != null && !isCloseEnough(maid, pickup)) {
                walkTo(maid, PosUtil.findSafeWalkPos(level, maid, pickup), pickup);
            }
        }

        Extraction.Status status = extraction.tick(level, maid);
        if (status == Extraction.Status.RUNNING) {
            BlockPos pickup = extraction.pickupPos();
            if (pickup != null && !isCloseEnough(maid, pickup)) {
                if (gameTime % 10 == 0) {
                    walkTo(maid, PosUtil.findSafeWalkPos(level, maid, pickup), pickup);
                }
                super.tick(level, maid, gameTime);
            }
            return;
        }

        if (status == Extraction.Status.DONE) {
            BlockPos pickup = extraction.pickupPos();
            if (pickup != null && !isCloseEnough(maid, pickup)) {
                if (gameTime % 10 == 0) {
                    walkTo(maid, PosUtil.findSafeWalkPos(level, maid, pickup), pickup);
                }
                super.tick(level, maid, gameTime);
                return;
            }
            finish(level, maid, extraction);
        }

        extractions.remove(maid);
        extractionStorages.remove(maid);
        extractionSources.remove(maid);
        pendingSource.remove(maid);
        doStop(level, maid, gameTime);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        Extraction extraction = extractions.remove(maid);
        if (extraction != null) {
            if (extraction.tick(level, maid) == Extraction.Status.DONE) {
                finish(level, maid, extraction);
            } else {
                extraction.cancel(level);
            }
        }

        extractionStorages.remove(maid);
        extractionSources.remove(maid);
        pendingSource.remove(maid);
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 1);
        super.stop(level, maid, gameTime);
    }

    private void finish(ServerLevel level, EntityMaid maid, Extraction extraction) {
        ServingRequest.Source source = extractionSources.get(maid);
        if (source == null) return;

        IMaidStorage storage = extractionStorages.get(maid);
        if (storage == null) {
            storage = MaidStorageRegistry.tryGetAt(level, source.pos());
        }
        if (storage == null) return;

        int inserted = InvUtil.insertExtracted(level, source.pos(), storage, maid.getAvailableInv(false),
                extraction.result(), source.count());
        if (inserted > 0) {
            maid.swing(InteractionHand.MAIN_HAND);
        }
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 1);
    }

    @Nullable
    private ServingRequest.Source findSource(ServingRequest request, BlockPos pos) {
        for (ServingRequest.Source source : request.sources) {
            if (source.pos().equals(pos)) {
                return source;
            }
        }
        return null;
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
