package com.mastermarisa.maid_restaurant.maid.behavior.chef;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.plan.NodePlanner;
import com.mastermarisa.maid_restaurant.core.plan.PlanAction;
import com.mastermarisa.maid_restaurant.core.plan.Resolution;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.core.tree.Progress;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.MaidWorldView;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.maid.ChefScheduler;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.maid.behavior.base.MaidMoveToTask;
import com.mastermarisa.maid_restaurant.utils.ChatBubbleUtil;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.utils.MemoryUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class MaidGatherMaterialTask extends MaidMoveToTask {
    public static final String UID = "GatherMaterial";

    private final Map<EntityMaid, RecipeNode> pendingNode = new WeakHashMap<>();

    public MaidGatherMaterialTask(int maxInterval, float movementSpeed, double closeEnoughDist) {
        super(maxInterval, movementSpeed, closeEnoughDist);
    }

    @Override
    public String getUID() { return UID; }

    @Override
    protected TargetType getTargetType() { return TargetType.GATHER_MATERIAL; }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;
        if (MemoryUtil.isTarget(maid, TargetType.EXECUTE_COOK_STEP)) return false;

        PlanAction action = ChefScheduler.nextAction(level, maid);
        if (action == null) return false;

        if (!(action.resolution() instanceof Resolution.Fetch)
                && !(action.resolution() instanceof Resolution.Impossible)) {
            return false;
        }

        pendingNode.put(maid, action.node());
        return true;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        RecipeNode node = pendingNode.get(maid);
        if (node == null) return;

        Ingredient ingredient = node.getIngredient();
        if (ingredient.isEmpty()) {
            pendingNode.remove(maid);
            return;
        }

        if (ChefScheduler.getStorageZone(maid) == null) return;

        Resolution resolution = node.getResolution();
        if (!(resolution instanceof Resolution.Fetch fetch)) {
            complainMissing(maid, node, ingredient);
            return;
        }

        BlockPos best = fetch.target().pos();

        if (isCloseEnough(maid, best)) {
            take(level, maid, best, node);
            ChatBubbleUtil.removeChatBubble(maid);
            return;
        }

        ChatBubbleUtil.removeChatBubble(maid);
        walkTo(maid, best);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        RecipeNode node = pendingNode.remove(maid);
        BlockPos target = getTargetPos(maid);

        if (node != null && target != null && isCloseEnough(maid, target)
                && node.getResolution() instanceof Resolution.Fetch) {
            take(level, maid, target, node);
        }

        super.stop(level, maid, gameTime);
    }

    private void take(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));
        try {
            IItemHandler maidInv = maid.getAvailableInv(false);
            WorldContext world = new WorldContext(MaidWorldView.of(maidInv), LevelRecipeLookup.of(level));
            int count = requiredAmount(level, maid, node, world);

            if (count <= 0) {
                node.setProgress(Progress.DONE);
                return;
            }

            IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
            if (storage == null) return;

            maid.swing(InteractionHand.OFF_HAND);
            if (InvUtil.take(level, pos, storage, maidInv, node.getIngredient(), count)) {
                node.setProgress(Progress.DONE);
            }
        } finally {
            CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
        }
    }

    private static int requiredAmount(ServerLevel level, EntityMaid maid, RecipeNode node, WorldContext world) {
        RecipeNode parent = node.getParent();
        if (parent == null) {
            return node.calculateCount(world);
        }
        List<CountedItem> inPlace = ChefScheduler.getExistedInputs(level, maid, parent);
        int parentCount = parent.calculateCount(world);
        return NodePlanner.childDeficit(parent, node, parentCount, world, inPlace);
    }

    private void complainMissing(EntityMaid maid, RecipeNode node, Ingredient ingredient) {
        if (!node.isLeaf()) return;

        ChatBubbleUtil.setTextChatBubble(maid, Component.translatable(
                "message.maid_restaurant.missing_item",
                ingredient.getItems()[0].getDisplayName().copy().withStyle(ChatFormatting.GRAY)));
    }
}
