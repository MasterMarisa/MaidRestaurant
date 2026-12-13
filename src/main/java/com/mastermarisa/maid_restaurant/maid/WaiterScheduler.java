package com.mastermarisa.maid_restaurant.maid;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.handler.BaubleItemHandler;
import com.github.tartaricacid.touhoulittlemaid.item.bauble.BaubleManager;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;

public class WaiterScheduler {
    /**
     * 获取女仆装备的服务员执照
     * @param maid 女仆
     * @return 执照物品,若无则返还 ItemStack.EMPTY
     */
    public static ItemStack getWaiterLicense(EntityMaid maid) {
        BaubleItemHandler handler = maid.getMaidBauble();
        int index = handler.getBaubleSlot(BaubleManager.getBauble(ModItems.WAITER_LICENSE));
        if (index == -1) {
            return ItemStack.EMPTY;
        }
        return handler.getStackInSlot(index);
    }

    @Nullable
    public static RestaurantKey getRestaurantKey(EntityMaid maid) {
        ItemStack license = getWaiterLicense(maid);
        if (license.isEmpty()) {
            return null;
        }
        RestaurantKey restaurant = RestaurantKey.get(license);
        if (restaurant.isEmpty()) {
            return null;
        }
        return restaurant;
    }

    @Nullable
    public static ServingRequest getOrClaimRequest(ServerLevel level, EntityMaid maid) {
        RestaurantKey restaurant = getRestaurantKey(maid);
        if (restaurant == null) {
            return null;
        }
        ServingRequestBus bus = ServingRequestBus.getInstance(level);
        return bus.claim(restaurant.uuid(), maid);
    }

    public static boolean isCurrent(ServerLevel level, EntityMaid maid, ServingRequest request) {
        RestaurantKey key = getRestaurantKey(maid);
        return key != null && ServingRequestBus.getInstance(level).getClaimed(key.uuid(), maid) == request;
    }

    public static boolean update(ServerLevel level, EntityMaid maid, ServingRequest request,
                                 Consumer<ServingRequest> change) {
        RestaurantKey key = getRestaurantKey(maid);
        return key != null && ServingRequestBus.getInstance(level).updateClaimed(key.uuid(), maid, request, change);
    }

    public static void delivered(ServerLevel level, EntityMaid maid, ServingRequest request, int amount) {
        if (amount < request.count) {
            update(level, maid, request, current -> current.delivered(amount));
        } else {
            RestaurantKey key = getRestaurantKey(maid);
            if (key == null) return;
            ServingRequestBus bus = ServingRequestBus.getInstance(level);
            if (bus.getClaimed(key.uuid(), maid) == request) bus.submit(key.uuid(), maid);
        }
    }

    public static void retry(ServerLevel level, EntityMaid maid, ServingRequest request) {
        long now = level.getGameTime();
        RestaurantKey key = getRestaurantKey(maid);
        if (key == null || !request.ready(now)) return;
        ServingRequestBus bus = ServingRequestBus.getInstance(level);
        if (!request.retriesExhausted()) {
            bus.updateClaimed(key.uuid(), maid, request, current -> current.retryLater(now));
            return;
        }

        if (bus.getClaimed(key.uuid(), maid) != request) return;
        bus.submit(key.uuid(), maid);
        returnCarried(level, maid, request);
        UUID owner = RestaurantRegistry.get(level.getServer()).ownerOf(key.uuid());
        var player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("message.maid_restaurant.delivery_timeout",
                    key.name(), maid.getDisplayName(), request.count));
        }
        MaidRestaurant.LOGGER.warn("Delivery {} at {} timed out with {} undelivered", request.id, key.uuid(), request.count);
    }

    private static void returnCarried(ServerLevel level, EntityMaid maid, ServingRequest request) {
        var pos = request.returnPos();
        if (pos == null || !request.canDeliver(maid.getUUID()) || !level.hasChunkAt(pos)) return;
        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return;
        for (ItemStack stack : InvUtil.extractPartial(maid.getAvailableInv(false), request.carried(), request.dish, false)) {
            ItemStack leftover = storage.insert(level, pos, stack, false);
            if (!leftover.isEmpty()) InvUtil.getItemToMaid(maid, leftover);
        }
    }
}
