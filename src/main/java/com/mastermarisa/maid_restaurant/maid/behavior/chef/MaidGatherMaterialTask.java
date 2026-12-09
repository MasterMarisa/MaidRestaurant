package com.mastermarisa.maid_restaurant.maid.behavior.chef;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.IMaidStorage.Extraction;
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
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class MaidGatherMaterialTask extends MaidMoveToTask {
    public static final String UID = "GatherMaterial";

    private final Map<EntityMaid, RecipeNode> pendingNode = new WeakHashMap<>();
    private final Map<EntityMaid, Extraction> extractions = new WeakHashMap<>();
    private final Map<EntityMaid, Integer> extractionCounts = new WeakHashMap<>();
    private final Map<EntityMaid, BlockPos> extractionSources = new WeakHashMap<>();
    private final Map<EntityMaid, IMaidStorage> extractionStorages = new WeakHashMap<>();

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

        ChatBubbleUtil.removeChatBubble(maid);
        walkTo(maid, fetch.target().pos());
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        if (extractions.containsKey(maid)) return true;

        BlockPos target = getTargetPos(maid);
        if (target != null && isCloseEnough(maid, target)) return true;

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
            BlockPos target = getTargetPos(maid);
            if (target == null || !isCloseEnough(maid, target)) {
                super.tick(level, maid, gameTime);
                return;
            }

            if (!beginExtraction(level, maid, target)) {
                doStop(level, maid, gameTime);
                return;
            }

            extraction = extractions.get(maid);
            if (extraction == null) return;
        }

        Extraction.Status status = extraction.tick(level, maid);
        if (status == Extraction.Status.RUNNING) {
            BlockPos pickup = extraction.pickupPos();
            if (pickup != null && !isCloseEnough(maid, pickup)) {
                if (gameTime % 10 == 0) {
                    walkTo(maid, pickup);
                }
                super.tick(level, maid, gameTime);
            }
            return;
        }

        if (status == Extraction.Status.DONE) {
            BlockPos pickup = extraction.pickupPos();
            if (pickup != null && !isCloseEnough(maid, pickup)) {
                if (gameTime % 10 == 0) {
                    walkTo(maid, pickup);
                }
                super.tick(level, maid, gameTime);
                return;
            }
            finishExtraction(level, maid, extraction);
        } else {
            failExtraction(maid);
        }

        extractions.remove(maid);
        extractionCounts.remove(maid);
        extractionSources.remove(maid);
        extractionStorages.remove(maid);
        doStop(level, maid, gameTime);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        Extraction extraction = extractions.remove(maid);
        if (extraction != null) {
            if (extraction.tick(level, maid) == Extraction.Status.DONE) {
                finishExtraction(level, maid, extraction);
            } else {
                extraction.cancel(level);
            }
        }

        extractionCounts.remove(maid);
        extractionSources.remove(maid);
        extractionStorages.remove(maid);
        pendingNode.remove(maid);
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
        super.stop(level, maid, gameTime);
    }

    private boolean beginExtraction(ServerLevel level, EntityMaid maid, BlockPos pos) {
        RecipeNode node = pendingNode.get(maid);
        if (node == null) return false;

        Ingredient ingredient = node.getIngredient();
        if (ingredient.isEmpty()) return false;

        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return false;

        WorldContext world = new WorldContext(MaidWorldView.of(maid.getAvailableInv(false)), LevelRecipeLookup.of(level));
        int count = requiredAmount(level, maid, node, world);
        if (count <= 0) {
            node.setProgress(Progress.DONE);
            return false;
        }

        Extraction extraction = storage.beginExtract(level, pos, ingredient, count);
        if (extraction == null) return false;

        extractions.put(maid, extraction);
        extractionCounts.put(maid, count);
        extractionSources.put(maid, pos);
        extractionStorages.put(maid, storage);

        BlockPos pickup = extraction.pickupPos();
        if (pickup != null && !isCloseEnough(maid, pickup)) {
            walkTo(maid, pickup);
        }
        return true;
    }

    private void finishExtraction(ServerLevel level, EntityMaid maid, Extraction extraction) {
        RecipeNode node = pendingNode.get(maid);
        if (node == null) return;

        BlockPos source = extractionSources.get(maid);
        if (source == null) {
            source = getTargetPos(maid);
        }
        if (source == null) return;

        IMaidStorage storage = extractionStorages.get(maid);
        if (storage == null) {
            storage = MaidStorageRegistry.tryGetAt(level, source);
        }
        if (storage == null) return;

        int expected = extractionCounts.getOrDefault(maid, 0);
        int inserted = InvUtil.insertExtracted(level, source, storage, maid.getAvailableInv(false), extraction.result(), expected);
        if (inserted >= expected) {
            node.setProgress(Progress.DONE);
        }
    }

    private void failExtraction(EntityMaid maid) {
        RecipeNode node = pendingNode.get(maid);
        if (node != null) {
            complainMissing(maid, node, node.getIngredient());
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
