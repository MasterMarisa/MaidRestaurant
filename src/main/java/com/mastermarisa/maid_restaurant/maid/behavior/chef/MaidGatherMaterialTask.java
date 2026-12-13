package com.mastermarisa.maid_restaurant.maid.behavior.chef;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.IMaidStorage.Extraction;
import com.mastermarisa.maid_restaurant.core.plan.NodePlanner;
import com.mastermarisa.maid_restaurant.core.plan.PlanAction;
import com.mastermarisa.maid_restaurant.core.plan.Resolution;
import com.mastermarisa.maid_restaurant.core.ship.SpaceFeedback;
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
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class MaidGatherMaterialTask extends MaidMoveToTask {
    public static final String UID = "GatherMaterial";

    private final Map<EntityMaid, RecipeNode> pendingNode = new WeakHashMap<>();
    private final Map<EntityMaid, List<Resolution.FetchEntry>> pendingBatch = new WeakHashMap<>();
    private final Map<EntityMaid, BlockPos> pendingTargets = new WeakHashMap<>();
    private final Map<EntityMaid, Extraction> extractions = new WeakHashMap<>();
    private final Map<EntityMaid, List<Resolution.FetchEntry>> batchEntries = new WeakHashMap<>();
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

        if (action.resolution() instanceof Resolution.FetchBatch batch) {
            if (batch.entries().isEmpty()) return false;
            pendingBatch.put(maid, batch.entries());
            pendingTargets.put(maid, batch.target().pos());
            pendingNode.put(maid, batch.entries().getFirst().node());
            return true;
        }

        if (!(action.resolution() instanceof Resolution.Fetch)
                && !(action.resolution() instanceof Resolution.Impossible)) {
            return false;
        }

        pendingBatch.remove(maid);
        pendingTargets.put(maid, action.resolution() instanceof Resolution.Fetch fetch
                ? fetch.target().pos() : null);
        pendingNode.put(maid, action.node());
        return true;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        List<Resolution.FetchEntry> batch = pendingBatch.get(maid);
        if (batch != null && batch.size() > 1) {
            BlockPos target = pendingTargets.get(maid);
            if (target == null) return;
            ChatBubbleUtil.removeChatBubble(maid);
            walkTo(maid, target);
            return;
        }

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
            finishExtraction(level, maid, extraction);
        } else {
            failExtraction(maid);
        }

        extractions.remove(maid);
        extractionCounts.remove(maid);
        extractionSources.remove(maid);
        extractionStorages.remove(maid);
        batchEntries.remove(maid);
        pendingBatch.remove(maid);
        pendingTargets.remove(maid);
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
        batchEntries.remove(maid);
        pendingBatch.remove(maid);
        pendingTargets.remove(maid);
        pendingNode.remove(maid);
        CheckRateHelper.setRemainingTicks(maid.getUUID(), UID, 5);
        super.stop(level, maid, gameTime);
    }

    private boolean beginExtraction(ServerLevel level, EntityMaid maid, BlockPos pos) {
        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return false;

        List<Resolution.FetchEntry> batch = pendingBatch.get(maid);
        if (batch != null && batch.size() > 1) {
            List<IMaidStorage.BatchRequest> requests = new ArrayList<>();
            int total = 0;
            for (Resolution.FetchEntry entry : batch) {
                requests.add(new IMaidStorage.BatchRequest(entry.ingredient(), entry.amount()));
                total += entry.amount();
            }

            Extraction extraction = storage.beginExtractBatch(level, pos, requests);
            if (extraction == null) return false;

            extractions.put(maid, extraction);
            extractionCounts.put(maid, total);
            extractionSources.put(maid, pos);
            extractionStorages.put(maid, storage);
            batchEntries.put(maid, batch);

            BlockPos pickup = extraction.pickupPos();
            if (pickup != null && !isCloseEnough(maid, pickup)) {
                walkTo(maid, PosUtil.findSafeWalkPos(level, maid, pickup), pickup);
            }
            return true;
        }

        RecipeNode node = pendingNode.get(maid);
        if (node == null) return false;

        Ingredient ingredient = node.getIngredient();
        if (ingredient.isEmpty()) return false;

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
            walkTo(maid, PosUtil.findSafeWalkPos(level, maid, pickup), pickup);
        }
        return true;
    }

    private void finishExtraction(ServerLevel level, EntityMaid maid, Extraction extraction) {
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

        List<Resolution.FetchEntry> batch = batchEntries.get(maid);
        if (batch != null) {
            finishBatch(level, maid, extraction, source, storage, batch);
            return;
        }

        RecipeNode node = pendingNode.get(maid);
        if (node == null) return;

        int expected = extractionCounts.getOrDefault(maid, 0);
        int inserted = InvUtil.insertExtracted(level, source, storage, maid.getAvailableInv(false), extraction.result(), expected);
        if (inserted >= expected) {
            node.setProgress(Progress.DONE);
        }
    }

    private void finishBatch(ServerLevel level, EntityMaid maid, Extraction extraction, BlockPos source,
                             IMaidStorage storage, List<Resolution.FetchEntry> batch) {
        List<ItemStack> remaining = new ArrayList<>(extraction.result());

        for (Resolution.FetchEntry entry : batch) {
            int need = entry.required();
            List<ItemStack> subset = new ArrayList<>();

            for (int i = 0; i < remaining.size() && need > 0; ) {
                ItemStack stack = remaining.get(i);
                if (!entry.ingredient().test(stack)) {
                    i++;
                    continue;
                }

                int take = Math.min(stack.getCount(), need);
                ItemStack part = stack.split(take);
                subset.add(part);
                need -= part.getCount();

                if (stack.isEmpty()) {
                    remaining.remove(i);
                } else {
                    i++;
                }
            }

            int inserted = InvUtil.insertExtracted(level, source, storage, maid.getAvailableInv(false), subset, entry.required());
            if (inserted >= entry.required()) {
                entry.node().setProgress(Progress.DONE);
            }
        }

        InvUtil.returnExtracted(level, source, storage, remaining);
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

        if (SpaceFeedback.zoneUnavailable(maid, ChefScheduler.getStorageZone(maid))) {
            ChatBubbleUtil.setTextChatBubble(maid, Component.translatable(
                    "message.maid_restaurant.storage_zone_other_ship"));
            return;
        }

        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) return;

        ChatBubbleUtil.setTextChatBubble(maid, Component.translatable(
                "message.maid_restaurant.missing_item",
                items[0].getDisplayName().copy().withStyle(ChatFormatting.GRAY)));
    }
}
