package com.mastermarisa.maid_restaurant.maid;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.handler.BaubleItemHandler;
import com.github.tartaricacid.touhoulittlemaid.item.bauble.BaubleManager;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.plan.*;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.core.tree.Progress;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.task_data.ChefInformation;
import com.mastermarisa.maid_restaurant.data.task_data.WorkBlockCache;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.init.ModTaskDataKeys;
import com.mastermarisa.maid_restaurant.utils.BlockUsageUtil;
import com.mastermarisa.maid_restaurant.utils.IngredientUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class ChefScheduler {
    /**
     * 获取女仆装备的厨师执照
     * @param maid 女仆
     * @return 执照物品,若无则返还 ItemStack.EMPTY
     */
    public static ItemStack getChefLicense(EntityMaid maid) {
        BaubleItemHandler handler = maid.getMaidBauble();
        int index = handler.getBaubleSlot(BaubleManager.getBauble(ModItems.CHEF_LICENSE));
        if (index == -1) {
            return ItemStack.EMPTY;
        }
        return handler.getStackInSlot(index);
    }

    /**
     * 获取该女仆定义的工作区
     * @param maid 女仆实体
     * @return 工作区
     */
    @Nullable
    public static AbstractZone getWorkZone(EntityMaid maid) {
        ItemStack license = getChefLicense(maid);
        if (license.isEmpty()) {
            return null;
        }
        ChefInformation chefInfo = maid.getData(ModTaskDataKeys.CHEF_INFO);
        if (chefInfo == null) {
            return null;
        }
        return chefInfo.getWorkZone();
    }

    /**
     * 获取该女仆定义的储存区
     * @param maid 女仆实体
     * @return 储存区
     */
    @Nullable
    public static AbstractZone getStorageZone(EntityMaid maid) {
        ItemStack license = getChefLicense(maid);
        if (license.isEmpty()) {
            return null;
        }
        ChefInformation chefInfo = maid.getData(ModTaskDataKeys.CHEF_INFO);
        if (chefInfo == null) {
            return null;
        }
        return chefInfo.getStorageZone();
    }

    /**
     * 获取该女仆定义的备餐区
     * @param maid 女仆实体
     * @return 备餐区
     */
    @Nullable
    public static AbstractZone getPrepZone(EntityMaid maid) {
        ItemStack license = getChefLicense(maid);
        if (license.isEmpty()) {
            return null;
        }
        ChefInformation chefInfo = maid.getData(ModTaskDataKeys.CHEF_INFO);
        if (chefInfo == null) {
            return null;
        }
        return chefInfo.getPrepZone();
    }

    @Nullable
    public static RestaurantKey getRestaurantKey(EntityMaid maid) {
        ItemStack license = getChefLicense(maid);
        if (license.isEmpty()) {
            return null;
        }
        RestaurantKey restaurant = RestaurantKey.get(license);
        if (restaurant.isEmpty()) {
            return null;
        }
        return restaurant;
    }

    /**
     * 获取或认领当前女仆对应的委托
     * @param level 所在世界
     * @param maid  女仆实体
     * @return 当前已认领或新认领的委托
     */
    @Nullable
    public static CookingRequest getOrClaimRequest(ServerLevel level, EntityMaid maid) {
        RestaurantKey restaurant = getRestaurantKey(maid);
        if (restaurant == null) {
            return null;
        }
        CookingRequestBus bus = CookingRequestBus.getInstance(level);
        CookingRequest request = bus.getClaimed(restaurant.uuid(), maid);
        if (request == null) {
            request = bus.claim(restaurant.uuid(), maid);
        }
        return request;
    }

    /**
     * 释放当前女仆占用的委托
     * @param level 所在世界
     * @param maid  女仆实体
     */
    public static void releaseRequest(ServerLevel level, EntityMaid maid) {
        RestaurantKey restaurant = getRestaurantKey(maid);
        if (restaurant != null) {
            CookingRequestBus.getInstance(level).release(restaurant.uuid(), maid);
        }
    }

    public static void submitRequest(ServerLevel level, EntityMaid maid) {
        RestaurantKey restaurant = getRestaurantKey(maid);
        if (restaurant == null) {
            return;
        }
        CookingRequestBus bus = CookingRequestBus.getInstance(level);
        CookingRequest request = bus.submit(restaurant.uuid(), maid);
        if (request != null && request.boundRequest != null) {
            ServingRequestBus.getInstance(level).enqueue(restaurant.uuid(), request.boundRequest);
        }
    }

    /**
     * 自顶向下规划出下一个可执行的动作,并把结论写到对应节点上
     * @return 无可执行动作时返回 null
     */
    @Nullable
    public static PlanAction nextAction(ServerLevel level, EntityMaid maid) {
        CookingRequest request = getOrClaimRequest(level, maid);
        if (request == null) {
            return null;
        }

        RecipeNode root = request.root;
        WorldContext world = WorldContext.of(maid, level);
        PlanInput input = new PlanInput(0, world, getExistedInputs(level, maid, root),
                MaidSupplySource.of(level, maid));
        PlanAction action = search(level, maid, root, world, input, NodePlanner.requiredCount(root, input));
        if (action != null && action.resolution() instanceof Resolution.Fetch fetch) {
            List<Resolution.FetchEntry> batch = collectFetchBatch(level, maid, root, fetch.target(), world);
            if (batch.size() > 1) {
                return new PlanAction(action.node(), new Resolution.FetchBatch(batch, fetch.target()));
            }
        }
        return action;
    }

    public static List<Resolution.FetchEntry> collectFetchBatch(ServerLevel level, EntityMaid maid,
                                                                 RecipeNode root, SupplyTarget target,
                                                                 WorldContext world) {
        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, target.pos());
        if (storage == null) {
            return List.of();
        }

        List<Resolution.FetchEntry> entries = new ArrayList<>();
        List<Available> available = new ArrayList<>();
        collectFetchNode(level, maid, root, root.calculateCount(world), world, storage, target.pos(), entries, available);
        return entries;
    }

    private static void collectFetchNode(ServerLevel level, EntityMaid maid, RecipeNode node, int required,
                                         WorldContext world, IMaidStorage storage, BlockPos pos,
                                         List<Resolution.FetchEntry> entries, List<Available> available) {
        if (required <= 0) {
            return;
        }

        Ingredient ingredient = node.getIngredient();
        int count = available(storage, level, pos, ingredient, available);
        if (count > 0) {
            int take = Math.min(required, count);
            entries.add(new Resolution.FetchEntry(node, ingredient, take, required));
            subtract(available, ingredient, take);
            return;
        }

        if (node.getChildren().isEmpty()) {
            return;
        }

        List<Need> needs = NodePlanner.childNeeds(node, required, world, getExistedInputs(level, maid, node));
        List<RecipeNode> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            collectFetchNode(level, maid, children.get(i), needs.get(i).amount(), world, storage, pos, entries, available);
        }
    }

    private static int available(IMaidStorage storage, ServerLevel level, BlockPos pos,
                                 Ingredient ingredient, List<Available> available) {
        for (Available entry : available) {
            if (IngredientUtil.equals(entry.ingredient(), ingredient)) {
                return entry.count();
            }
        }

        int count = storage.count(level, pos, ingredient);
        available.add(new Available(ingredient, count));
        return count;
    }

    private static void subtract(List<Available> available, Ingredient ingredient, int amount) {
        for (int i = 0; i < available.size(); i++) {
            Available entry = available.get(i);
            if (IngredientUtil.equals(entry.ingredient(), ingredient)) {
                available.set(i, new Available(entry.ingredient(), entry.count() - amount));
                return;
            }
        }
    }

    private record Available(Ingredient ingredient, int count) {
    }

    /**
     * 查找指定进度的节点
     * @param level    所在世界
     * @param maid     女仆实体
     * @param progress 目标进度
     * @return 第一个匹配的节点
     */
    @Nullable
    public static RecipeNode findNode(ServerLevel level, EntityMaid maid, Progress progress) {
        CookingRequest request = getOrClaimRequest(level, maid);
        if (request == null) {
            return null;
        }
        return request.root.findNode(progress);
    }

    /**
     * @param input    本节点的规划输入,由父节点装配
     * @param required 本节点已算好的缺口
     */
    @Nullable
    private static PlanAction search(ServerLevel level, EntityMaid maid, RecipeNode node,
                                     WorldContext world, PlanInput input, int required) {
        Resolution plan = NodePlanner.resolve(node, input, required);
        node.setResolution(plan);

        if (plan instanceof Resolution.Craft craft) {
            if (craft.ready()) {
                return new PlanAction(node, plan);
            }

            List<RecipeNode> children = node.getChildren();
            List<Need> needs = craft.children();
            for (int i = 0; i < children.size(); i++) {
                int childNeed = needs.get(i).amount();
                if (childNeed <= 0) continue;

                RecipeNode child = children.get(i);
                PlanInput childInput = new PlanInput(craft.need().amount(), world,
                        getExistedInputs(level, maid, child), input.supply());
                PlanAction action = search(level, maid, child, world, childInput, childNeed);
                if (action != null) {
                    return action;
                }
            }
            return new PlanAction(node, plan);
        }

        if (plan instanceof Resolution.Satisfied) {
            return null;
        }

        if (plan instanceof Resolution.Impossible && !node.isLeaf()) {
            return null;
        }
        return new PlanAction(node, plan);
    }

    public static List<CountedItem> getExistedInputs(ServerLevel level, EntityMaid maid, @Nullable RecipeNode node) {
        if (node == null || node.isLeaf()) {
            return List.of();
        }

        WorkBlockCache cache = maid.getData(ModTaskDataKeys.WORK_BLOCK_CACHE);
        if (cache == null || BlockUsageUtil.isUsed(level, cache.getPos())) {
            return List.of();
        }

        ICookCapability capability = node.getCapability();
        if (capability == null || !capability.getID().equals(cache.getCapabilityID())) {
            return List.of();
        }

        AbstractZone zone = ChefScheduler.getWorkZone(maid);
        if (zone == null || !zone.contains(cache.getPos())) {
            return List.of();
        }

        if (capability.isValidWorkBlock(level, cache.getPos())) {
            return capability.getExistedInputs(level, cache.getPos(), node);
        }
        return List.of();
    }
}
