package com.mastermarisa.maid_restaurant.uitls;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.handler.BaubleItemHandler;
import com.github.tartaricacid.touhoulittlemaid.item.bauble.BaubleManager;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.WaiterLicenseItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class WaiterScheduler {
    /**
     * 获取女仆装备的厨师执照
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
        RestaurantKey restaurant = WaiterLicenseItem.getRestaurantKey(license);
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
        return bus.claim(restaurant, maid);
    }

    public static void submitRequest(ServerLevel level, EntityMaid maid) {
        RestaurantKey restaurant = getRestaurantKey(maid);
        if (restaurant == null) {
            return;
        }
        ServingRequestBus bus = ServingRequestBus.getInstance(level);
        bus.submit(restaurant, maid);
    }
}
