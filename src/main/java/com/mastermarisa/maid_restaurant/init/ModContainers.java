package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.inventory.container.ChefLicenseContainer;
import com.mastermarisa.maid_restaurant.inventory.container.RestaurantCoreContainer;
import com.mastermarisa.maid_restaurant.inventory.container.RestockOrderContainer;
import com.mastermarisa.maid_restaurant.inventory.container.WaiterLicenseContainer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ModContainers {
    DeferredRegister<MenuType<?>> CONTAINER_TYPES = DeferredRegister.create(Registries.MENU, MaidRestaurant.MOD_ID);

    DeferredHolder<MenuType<?>, MenuType<ChefLicenseContainer>> CHEF_LICENSE_CONTAINER = CONTAINER_TYPES.register("chef_license_container", () -> ChefLicenseContainer.TYPE);
    DeferredHolder<MenuType<?>, MenuType<WaiterLicenseContainer>> WAITER_LICENSE_CONTAINER = CONTAINER_TYPES.register("waiter_license_container", () -> WaiterLicenseContainer.TYPE);
    DeferredHolder<MenuType<?>, MenuType<RestaurantCoreContainer>> RESTAURANT_CORE_CONTAINER = CONTAINER_TYPES.register("restaurant_core_container", () -> RestaurantCoreContainer.TYPE);
    DeferredHolder<MenuType<?>, MenuType<RestockOrderContainer>> RESTOCK_ORDER_CONTAINER = CONTAINER_TYPES.register("restock_order_container", () -> RestockOrderContainer.TYPE);
}
