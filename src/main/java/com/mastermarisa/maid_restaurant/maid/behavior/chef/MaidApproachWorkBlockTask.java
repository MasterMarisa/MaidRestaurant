package com.mastermarisa.maid_restaurant.maid.behavior.chef;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.plan.PlanAction;
import com.mastermarisa.maid_restaurant.core.plan.Resolution;
import com.mastermarisa.maid_restaurant.core.ship.SpaceFeedback;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import com.mastermarisa.maid_restaurant.core.tree.Progress;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.data.task_data.WorkBlockCache;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.init.ModTaskDataKeys;
import com.mastermarisa.maid_restaurant.maid.ChefScheduler;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.utils.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

public class MaidApproachWorkBlockTask extends MaidMoveToTask {
    public static final String UID = "ApproachWorkBlock";

    private final Map<EntityMaid, RecipeNode> pendingNode = new WeakHashMap<>();

    public MaidApproachWorkBlockTask(int maxInterval, float movementSpeed, double closeEnoughDist) {
        super(maxInterval, movementSpeed, closeEnoughDist);
    }

    @Override
    public String getUID() { return UID; }

    @Override
    protected TargetType getTargetType() { return TargetType.APPROACH_WORK_BLOCK; }

    @Override
    protected boolean shouldClearTarget(EntityMaid maid) {
        return !MemoryUtil.isTarget(maid, TargetType.EXECUTE_COOK_STEP);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;
        if (MemoryUtil.isTarget(maid, TargetType.EXECUTE_COOK_STEP)) return false;

        PlanAction action = ChefScheduler.nextAction(level, maid);
        if (action == null || !isReadyToCook(action.resolution())) return false;

        pendingNode.put(maid, action.node());
        return true;
    }

    private static boolean isReadyToCook(Resolution resolution) {
        return resolution instanceof Resolution.Craft craft && craft.ready();
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        RecipeNode node = pendingNode.get(maid);
        if (node == null) return;

        ICookCapability capability = node.getCapability();
        AbstractZone zone = ChefScheduler.getWorkZone(maid);
        if (capability == null || zone == null) return;

        BlockPos workPos = getCachedPos(level, maid, node);
        if (workPos == null) workPos = capability.searchWorkBlock(level, zone, maid);

        if (workPos == null) {
            if (SpaceFeedback.zoneUnavailable(maid, zone)) {
                ChatBubbleUtil.setTextChatBubble(maid, Component.translatable(
                        "message.maid_restaurant.work_zone_other_ship"));
                return;
            }
            ChatBubbleUtil.setTextChatBubble(maid, Component.translatable(
                    "message.maid_restaurant.no_free_block",
                    capability.getIcon().getDisplayName().copy().withStyle(ChatFormatting.GRAY)));
            return;
        }

        BlockPos target = workPos.immutable();
        if (isCloseEnough(maid, target)) {
            onReached(level, maid, target, node);
            return;
        }

        ChatBubbleUtil.removeChatBubble(maid);
        BlockPos walkPos = PosUtil.findSafeWalkPos(level, maid, target);
        walkTo(maid, walkPos, target);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        RecipeNode node = pendingNode.remove(maid);
        BlockPos target = getTargetPos(maid);
        if (node != null && target != null && isCloseEnough(maid, target)) {
            onReached(level, maid, target, node);
        }

        super.stop(level, maid, gameTime);
    }

    private void onReached(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        if (BlockUsageUtil.isUsed(level, pos)) return;

        ICookCapability capability = node.getCapability();
        if (capability == null || !capability.isValidWorkBlock(level, pos)) {
            return;
        }

        node.setProgress(Progress.EXECUTING);
        BlockUsageUtil.add(level, pos, maid.getUUID());
        MemoryUtil.setTarget(maid, new BlockPosTracker(pos), TargetType.EXECUTE_COOK_STEP);
        maid.setData(ModTaskDataKeys.WORK_BLOCK_CACHE, new WorkBlockCache(pos, capability.getID()));
    }

    @Nullable
    private BlockPos getCachedPos(ServerLevel level, EntityMaid maid, RecipeNode node) {
        WorkBlockCache cache = maid.getData(ModTaskDataKeys.WORK_BLOCK_CACHE);
        ICookCapability capability = node.getCapability();
        if (cache == null || capability == null) return null;
        if (!capability.getID().equals(cache.getCapabilityID())) return null;

        AbstractZone zone = ChefScheduler.getWorkZone(maid);
        if (zone == null) return null;

        BlockPos pos = cache.getPos();
        if (!SpaceSupport.of(maid).accepts(pos, zone.getZoneSpace())) return null;
        if (BlockUsageUtil.isUsed(level, pos) || !zone.contains(pos)) return null;
        if (!capability.isValidWorkBlock(level, pos)) return null;

        return pos;
    }
}
