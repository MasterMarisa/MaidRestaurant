package com.mastermarisa.maid_restaurant.core.request;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.maid.task.TaskWaiter;
import com.mastermarisa.maid_restaurant.maid.WaiterScheduler;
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
        ServingRequestBus bus = BUS_MAP.computeIfAbsent(level, l -> l.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ServingRequestBus::new, ServingRequestBus::fromNBT),
                "serving_request_bus"
        ));
        bus.bind(level);
        return bus;
    }

    private static ServingRequestBus fromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        ServingRequestBus bus = new ServingRequestBus();
        bus.load(tag);
        return bus;
    }

    public void enqueue(UUID restaurant, ServingRequest request) {
        super.enqueue(restaurant, request, request.id);
    }

    @Override
    protected boolean isOwnerValid(ServerLevel level, UUID restaurant, ServingRequest request, UUID owner) {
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
        return restaurant.equals(RestaurantKey.get(itemStack).uuid());
    }

    @Override
    protected boolean isRequestValid(ServerLevel level, UUID restaurant, ServingRequest request) {
        // 异步提取可能已扣库存，缺货、目标失效由服务员按重试策略处理。
        return request.count > 0 && !request.dish.isEmpty();
    }

    @Override
    public void unload(ServerLevel level) {
        BUS_MAP.remove(level);
    }
}
