package com.mastermarisa.maid_restaurant.core.order;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.ISpecialOrder;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.RequestPool;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.core.storage.StorageRegistry;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RestockOrderProcessor implements ISpecialOrder {
    public static final ResourceLocation ID = MaidRestaurant.modLoc("restock_order");
    private static final int MAX_BATCH = 64;
    private static final int MAX_TARGETS = 16;
    public static final int MAX_VOLUME = 128;
    private static final long CACHE_TICKS = 2400L;
    private static final int MAX_CACHES = 256;

    private static final Map<UUID, ContainerCache> caches = new ConcurrentHashMap<>();

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean process(ServerLevel level, RestaurantKey restaurant, ItemStack order) {
        ItemStackHandler inventory = RestockOrderItem.getInventory(order);
        AbstractZone zone = RestockOrderItem.getZone(inventory);
        if (zone == null || zone.size() > MAX_VOLUME) {
            return false;
        }
        RecipeNode recipe = RestockOrderItem.getRecipe(inventory);
        if (recipe == null) {
            return false;
        }
        Ingredient ingredient = recipe.getIngredient();
        if (ingredient.isEmpty()) {
            return false;
        }
        int target = RestockOrderItem.getCount(order);
        if (target <= 0) {
            return false;
        }

        boolean changed = !RestockOrderItem.hasOrderId(order);
        UUID orderId = RestockOrderItem.getOrderId(order);

        List<Container> containers = containers(level, zone, orderId);
        if (containers.isEmpty()) {
            return changed;
        }

        int current = count(level, containers, ingredient, target);
        if (current >= target) {
            return changed;
        }
        int deficit = target - current - inflight(level, restaurant, orderId);
        if (deficit <= 0) {
            return changed;
        }

        List<ServingRequest.Target> targets = findTargets(level, containers, ingredient);
        if (targets.isEmpty()) {
            return changed;
        }

        int batch = Math.min(deficit, MAX_BATCH);
        CookingRequest request = new CookingRequest(recipe.copy());
        request.source = orderId;
        request.root.applyCount(LevelRecipeLookup.of(level), batch);
        ServingRequest bound = request.bindRequest(recipe.getIngredient(), batch);
        bound.targets = targets;
        CookingRequestBus.getInstance(level).enqueue(restaurant, request);
        return true;
    }

    private static List<Container> containers(ServerLevel level, AbstractZone zone, UUID orderId) {
        long gameTime = level.getGameTime();
        ContainerCache cache = caches.get(orderId);
        if (cache != null
                && cache.dimension().equals(level.dimension())
                && cache.zone().equals(zone)
                && gameTime - cache.builtAt() < CACHE_TICKS) {
            return cache.containers();
        }

        cache = new ContainerCache(level.dimension(), zone, collect(level, zone), gameTime);
        if (caches.size() >= MAX_CACHES) {
            caches.values().removeIf(entry -> gameTime - entry.builtAt() >= CACHE_TICKS);
            if (caches.size() >= MAX_CACHES) {
                caches.clear();
            }
        }
        caches.put(orderId, cache);
        return cache.containers();
    }

    private static List<Container> collect(ServerLevel level, AbstractZone zone) {
        List<Container> containers = new ArrayList<>();
        int volume = 0;
        for (BlockPos pos : zone) {
            if (++volume > MAX_VOLUME) {
                break;
            }
            IMaidStorage storage = StorageRegistry.tryGetAt(level, pos);
            if (storage != null) {
                containers.add(new Container(pos, storage));
            }
        }
        return containers;
    }

    private static int count(ServerLevel level, List<Container> containers, Ingredient ingredient, int limit) {
        long total = 0;
        for (Container container : containers) {
            total += container.storage().count(level, container.pos(), ingredient);
            if (total >= limit) {
                return limit;
            }
        }
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    private static List<ServingRequest.Target> findTargets(ServerLevel level, List<Container> containers,
                                                          Ingredient ingredient) {
        List<ServingRequest.Target> targets = new ArrayList<>();
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            return targets;
        }
        ItemStack sample = items[0].copyWithCount(1);
        for (Container container : containers) {
            if (container.storage().insert(level, container.pos(), sample, true).isEmpty()) {
                targets.add(new ServingRequest.Target(container.pos(), ServingRequest.Kind.STORAGE));
                if (targets.size() >= MAX_TARGETS) {
                    break;
                }
            }
        }
        return targets;
    }

    private static int inflight(ServerLevel level, RestaurantKey restaurant, UUID orderId) {
        int total = 0;
        RequestPool<CookingRequest> cooking = CookingRequestBus.getInstance(level).pool(restaurant);
        if (cooking != null) {
            for (var entry : cooking.getEntries()) {
                CookingRequest request = entry.getRequest();
                if (!orderId.equals(request.source)) {
                    continue;
                }
                total += request.root.getCount();
                if (request.boundRequest != null) {
                    for (ServingRequest.Source source : request.boundRequest.sources) {
                        total += source.count();
                    }
                }
            }
        }

        RequestPool<ServingRequest> serving = ServingRequestBus.getInstance(level).pool(restaurant);
        if (serving != null) {
            for (var entry : serving.getEntries()) {
                ServingRequest request = entry.getRequest();
                if (orderId.equals(request.source)) {
                    total += request.count;
                }
            }
        }
        return total;
    }

    private record Container(BlockPos pos, IMaidStorage storage) {}

    private record ContainerCache(ResourceKey<Level> dimension, AbstractZone zone,
                                  List<Container> containers, long builtAt) {}
}
