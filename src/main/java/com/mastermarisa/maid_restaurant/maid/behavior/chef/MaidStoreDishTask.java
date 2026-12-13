package com.mastermarisa.maid_restaurant.maid.behavior.chef;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.maid.ChefScheduler;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.utils.MemoryUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MaidStoreDishTask extends MaidMoveToTask {
    public static final String UID = "StoreDish";

    @Nullable
    private CookingRequest pending;

    public MaidStoreDishTask(int maxInterval, float movementSpeed, double closeEnoughDist) {
        super(maxInterval, movementSpeed, closeEnoughDist);
    }

    @Override
    public String getUID() { return UID; }

    @Override
    protected TargetType getTargetType() { return TargetType.STORE_DISH; }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;
        if (MemoryUtil.isTarget(maid, TargetType.EXECUTE_COOK_STEP)) return false;

        CookingRequest request = ChefScheduler.getOrClaimRequest(level, maid);
        return request != null && holdsDish(maid, request.root);
    }

    private static boolean holdsDish(EntityMaid maid, RecipeNode node) {
        return InvUtil.contains(maid.getAvailableInv(false), node.getIngredient(), node.getCount());
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        CookingRequest request = ChefScheduler.getOrClaimRequest(level, maid);
        if (request == null || !holdsDish(maid, request.root)) return;

        RecipeNode node = request.root;
        IItemHandler maidInv = maid.getAvailableInv(false);
        List<ItemStack> results = InvUtil.extractFull(maidInv, node.getCount(),
                node.getIngredient(), true);
        if (results.isEmpty()) {
            return;
        }

        AbstractZone zone = ChefScheduler.getPrepZone(maid);
        if (zone == null) return;

        BlockPos target = findStorageTarget(level, zone, results);
        if (target == null) return;

        if (isCloseEnough(maid, target)) {
            storeDish(level, maid, target, request);
            return;
        }

        pending = request;
        walkTo(maid, target);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos target = getTargetPos(maid);
        CookingRequest request = pending;
        pending = null;
        var restaurant = ChefScheduler.getRestaurantKey(maid);
        if (request != null && restaurant != null && target != null && isCloseEnough(maid, target)
                && CookingRequestBus.getInstance(level).getClaimed(restaurant.uuid(), maid) == request
                && holdsDish(maid, request.root)) {
            storeDish(level, maid, target, request);
        }

        super.stop(level, maid, gameTime);
    }

    private void storeDish(ServerLevel level, EntityMaid maid, BlockPos pos, CookingRequest request) {
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));

        RecipeNode node = request.root;
        IItemHandler maidInv = maid.getAvailableInv(false);
        List<ItemStack> results = InvUtil.extractPartial(maidInv, node.getCount(),
                node.getIngredient(), true);
        if (results.isEmpty()) {
            return;
        }

        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return;

        int inserted = 0;
        for (var stack : results) {
            inserted += stack.getCount() - storage.insert(level, pos, stack, false).getCount();
        }
        if (inserted == 0) return;

        InvUtil.extractFull(maidInv, inserted, node.getIngredient(), false);
        int stored = inserted;
        int remaining = node.getCount() - stored;
        if (remaining <= 0) {
            if (request.boundRequest != null) {
                request.boundRequest.sources.add(new ServingRequest.Source(pos, stored));
            }
            ChefScheduler.submitRequest(level, maid);
            CheckRateHelper.setRemainingTicks(maid.getUUID(), MaidGatherMaterialTask.UID, 5);
        } else {
            var restaurant = ChefScheduler.getRestaurantKey(maid);
            if (restaurant == null) return;
            CookingRequestBus.getInstance(level).updateClaimed(restaurant.uuid(), maid, request, current -> {
                if (current.boundRequest != null) {
                    current.boundRequest.sources.add(new ServingRequest.Source(pos, stored));
                }
                current.root.applyCount(LevelRecipeLookup.of(level), remaining);
            });
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
        }
    }

    @Nullable
    private BlockPos findStorageTarget(ServerLevel level, AbstractZone zone, List<ItemStack> results) {
        for (BlockPos pos : zone) {
            IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
            if (storage == null) continue;

            for (ItemStack stack : results) {
                int remain = storage.insert(level, pos, stack, true).getCount();
                if (remain < stack.getCount()) {
                    return pos;
                }
            }
        }
        return null;
    }
}
