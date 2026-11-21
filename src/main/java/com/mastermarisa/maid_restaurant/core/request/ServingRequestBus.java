package com.mastermarisa.maid_restaurant.core.request;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.storage.StorageRegistry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.item.WaiterLicenseItem;
import com.mastermarisa.maid_restaurant.maid.task.TaskWaiter;
import com.mastermarisa.maid_restaurant.uitls.WaiterScheduler;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ServingRequestBus extends RequestBus<ServingRequest> {
    private static final Map<ServerLevel, ServingRequestBus> BUS_MAP = new ConcurrentHashMap<>();

    public ServingRequestBus() {
        super(ServingRequest::fromNBT);
    }

    public static ServingRequestBus getInstance(ServerLevel level) {
        return BUS_MAP.computeIfAbsent(level, l -> l.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ServingRequestBus::new, ServingRequestBus::fromNBT),
                "serving_request_bus"
        ));
    }

    private static ServingRequestBus fromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        ServingRequestBus bus = new ServingRequestBus();
        bus.load(tag);
        return bus;
    }

    public boolean hasSource(ServerLevel level, ServingRequest request) {
        for (ServingRequest.Source source : request.sources) {
            IMaidStorage storage = StorageRegistry.tryGetAt(level, source.pos());
            if (storage != null && storage.count(level, source.pos(), request.dish) > 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void enqueue(RestaurantKey restaurant, ServingRequest request) {
        super.enqueue(restaurant, request, request.id);
    }

    @Override
    protected boolean isOwnerValid(ServerLevel level, RestaurantKey restaurant, ServingRequest request, UUID owner) {
        if (!(level.getEntity(owner) instanceof EntityMaid maid)) {
            return false;
        }
        if (!(maid.getTask() instanceof TaskWaiter)) {
            return false;
        }
        ItemStack itemStack = WaiterScheduler.getWaiterLicense(maid);
        if (itemStack.isEmpty()) {
            return false;
        }
        return restaurant.equals(WaiterLicenseItem.getRestaurantKey(itemStack));
    }

    @Override
    protected boolean isRequestValid(ServerLevel level, RestaurantKey restaurant, ServingRequest request) {
        if (request.count <= 0) {
            return false;
        }
        if (request.targets.isEmpty()) {
            return false;
        }
        return request.sources.isEmpty() || hasSource(level, request);
    }

    @Override
    public void unload(ServerLevel level) {
        BUS_MAP.remove(level);
    }
}
