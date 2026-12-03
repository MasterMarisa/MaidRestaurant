package com.mastermarisa.maid_restaurant.core.request;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.tree.RecipeStep;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.maid.ChefScheduler;
import com.mastermarisa.maid_restaurant.maid.task.TaskChef;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CookingRequestBus extends RequestBus<CookingRequest> {
    private static final Map<ServerLevel, CookingRequestBus> BUS_MAP = new ConcurrentHashMap<>();
    private static final long MAX_AGE_TICKS = 24000L;

    public CookingRequestBus() {
        super(CookingRequest::fromNBT);
    }

    public static CookingRequestBus getInstance(ServerLevel level) {
        CookingRequestBus bus = BUS_MAP.computeIfAbsent(level, l -> l.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CookingRequestBus::new, CookingRequestBus::fromNBT),
                "cooking_request_bus"
        ));
        bus.bind(level);
        return bus;
    }

    private static CookingRequestBus fromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        CookingRequestBus bus = new CookingRequestBus();
        bus.load(tag);
        return bus;
    }

    public void enqueue(UUID restaurant, CookingRequest request, long gameTime) {
        if (request.createdAt <= 0) {
            request.createdAt = gameTime;
        }
        super.enqueue(restaurant, request, request.id);
    }

    @Override
    protected boolean isOwnerValid(ServerLevel level, UUID restaurant, CookingRequest request, UUID owner) {
        if (!(level.getEntity(owner) instanceof EntityMaid maid)) {
            return false;
        }
        if (!(maid.getTask() instanceof TaskChef)) {
            return false;
        }
        ItemStack itemStack = ChefScheduler.getChefLicense(maid);
        if (itemStack.isEmpty()) {
            return false;
        }
        return restaurant.equals(RestaurantKey.get(itemStack).uuid());
    }

    @Override
    protected boolean isRequestValid(ServerLevel level, UUID restaurant, CookingRequest request) {
        if (request.root == null || !isResolvable(level, request.root)) {
            return false;
        }
        if (request.createdAt <= 0) {
            request.createdAt = level.getGameTime();
            return true;
        }
        return level.getGameTime() - request.createdAt <= MAX_AGE_TICKS;
    }

    private static boolean isResolvable(ServerLevel level, RecipeNode node) {
        if (node.getIngredient().isEmpty()) {
            return false;
        }
        RecipeStep step = node.getStep();
        if (step != null) {
            if (CookCapabilityRegistry.get(step.capabilityID()) == null) {
                return false;
            }
            if (level.getRecipeManager().byKey(step.recipeId()).isEmpty()) {
                return false;
            }
        }
        for (RecipeNode child : node.getChildren()) {
            if (!isResolvable(level, child)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void unload(ServerLevel level) {
        BUS_MAP.remove(level);
    }
}
