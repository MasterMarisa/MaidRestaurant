package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ModCreativeTabs {
    DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MaidRestaurant.MOD_ID);

    DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("item_group.maid_restaurant.main.name"))
            .icon(ModItems.CHEF_LICENSE.get()::getDefaultInstance)
            .displayItems((par, output) -> {
                output.accept(ModItems.CHEF_LICENSE.get());
                output.accept(ModItems.WAITER_LICENSE.get());
                output.accept(ModItems.POINTSET_ZONE_DEFINITION.get());
                output.accept(ModItems.CUBOID_ZONE_DEFINITION.get());
                output.accept(ModItems.COOKING_GUIDE.get());
                output.accept(ModItems.UNBOUND_MENU.get());
                output.accept(ModItems.PORTABLE_MENU.get());
                output.accept(ModItems.BELL_MENU.get());
                output.accept(ModItems.EXCLUSIVE_MENU.get());
                output.accept(ModItems.RESTAURANT_MANUAL.get());
                output.accept(ModItems.RESTOCK_ORDER.get());
                output.accept(ModItems.ORDER_BELL.get());
                output.accept(ModItems.RESTAURANT_CORE.get());
                output.accept(ModItems.CREATIVE_CRATE.get());
            }).build());
}
