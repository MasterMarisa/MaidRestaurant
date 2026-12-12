package com.mastermarisa.maid_restaurant.maid.behavior.waiter;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import com.mastermarisa.maid_restaurant.maid.WaiterScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;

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

        IItemHandler maidInv = maid.getAvailableInv(false);
        if (request.count == 0 || request.targets.isEmpty() || InvUtil.count(maidInv, request.dish) <= 0) {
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
            acceptTarget(level, maid, pos, request);
            return;
        }

        walkTo(maid, pos);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos target = getTargetPos(maid);
        if (target != null && isCloseEnough(maid, target)) {
            ServingRequest request = WaiterScheduler.getOrClaimRequest(level, maid);
            if (request != null && request.sources.isEmpty()) {
                acceptTarget(level, maid, target, request);
            }
        }

        super.stop(level, maid, gameTime);
    }

    private void acceptTarget(ServerLevel level, EntityMaid maid, BlockPos pos, ServingRequest request) {
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));
        if (request.targets.isEmpty()) {
            WaiterScheduler.submitRequest(level, maid);
            return;
        }

        IItemHandler maidInv = maid.getAvailableInv(false);
        ServingRequest.Target target = request.targets.removeFirst();
        List<ItemStack> toInsert = InvUtil.extractPartial(maidInv, request.count, request.dish, false);
        if (toInsert.isEmpty()) {
            WaiterScheduler.submitRequest(level, maid);
            return;
        }

        if (target.type() == ServingRequest.Kind.STORAGE) {
            insertIntoStorage(level, pos, request, toInsert);
        } else {
            placeBlockAt(level, maid, pos, request, toInsert);
        }

        for (ItemStack stack : toInsert) {
            if (!stack.isEmpty()) {
                InvUtil.getItemToMaid(maid, stack);
            }
        }

        if (request.targets.isEmpty()) {
            WaiterScheduler.submitRequest(level, maid);
        }
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
    }

    private void insertIntoStorage(ServerLevel level, BlockPos pos,
                                   ServingRequest request, List<ItemStack> toInsert) {
        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return;

        for (ItemStack stack : toInsert) {
            ItemStack rest = storage.insert(level, pos, stack.copy(), false);
            int inserted = stack.getCount() - rest.getCount();
            if (inserted == 0) break;
            stack.shrink(inserted);
            request.count -= inserted;
        }
    }

    private void placeBlockAt(ServerLevel level, EntityMaid maid, BlockPos pos,
                              ServingRequest request, List<ItemStack> toInsert) {
        if (!level.getBlockState(pos).canBeReplaced()) return;
        if (!level.getEntities(null, new AABB(pos)).isEmpty()) return;

        toInsert.stream()
                .filter(s -> s.getItem() instanceof BlockItem)
                .findAny()
                .ifPresent(stack -> {
                    Vec3 self = SpaceSupport.of(maid).positionIn(pos);
                    Direction dir = PosUtil.getHorizontalDirection(
                            pos.getX() - self.x, pos.getZ() - self.z);
                    ItemStack toPlace = stack.copyWithCount(1);
                    if (maid.placeItemBlock(InteractionHand.MAIN_HAND, pos, dir, toPlace)) {
                        stack.shrink(1);
                        request.count--;
                    }
                    maid.swing(InteractionHand.MAIN_HAND);
                });
    }

    private boolean isValidTarget(ServerLevel level, BlockPos pos, ServingRequest.Kind type, ItemStack dish) {
        return switch (type) {
            case STORAGE -> MaidStorageRegistry.tryGetAt(level, pos) != null;
            case PLACE_BLOCK -> level.getBlockState(pos).canBeReplaced() && dish.getItem() instanceof BlockItem;
        };
    }

    @Nullable
    private ServingRequest.Target findValidTarget(ServerLevel level, ServingRequest request) {
        ItemStack itemStack = request.dish.getItems()[0];
        Iterator<ServingRequest.Target> it = request.targets.iterator();
        while (it.hasNext()) {
            ServingRequest.Target target = it.next();
            if (!isValidTarget(level, target.pos(), target.type(), itemStack)) {
                it.remove();
                continue;
            }
            return target;
        }
        return null;
    }
}
