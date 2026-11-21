package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.item.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ModItems {
    DeferredRegister.Items ITEMS = DeferredRegister.createItems(MaidRestaurant.MOD_ID);

    DeferredItem<Item> COOKING_GUIDE = ITEMS.registerItem("cooking_guide", CookingGuideItem::new, new Item.Properties());
    DeferredItem<Item> CHEF_LICENSE = ITEMS.registerItem("chef_license", ChefLicenseItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> WAITER_LICENSE = ITEMS.registerItem("waiter_license", WaiterLicenseItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> CUBOID_ZONE_DEFINITION = ITEMS.registerItem("cuboid_zone_definition", CuboidZoneDefinitionItem::new, new Item.Properties());
    DeferredItem<Item> POINTSET_ZONE_DEFINITION = ITEMS.registerItem("pointset_zone_definition", PointsetZoneDefinitionItem::new, new Item.Properties());
    DeferredItem<Item> UNBOUND_MENU = ITEMS.registerItem("unbound_menu", UnboundMenuItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> PORTABLE_MENU = ITEMS.registerItem("portable_menu", PortableMenuItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> BELL_MENU = ITEMS.registerItem("bell_menu", BellMenuItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> EXCLUSIVE_MENU = ITEMS.registerItem("exclusive_menu", ExclusiveMenuItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> RESTAURANT_MANUAL = ITEMS.registerItem("restaurant_manual", RestaurantManualItem::new, new Item.Properties().stacksTo(1));
    DeferredItem<Item> RESTOCK_ORDER = ITEMS.registerItem("restock_order", RestockOrderItem::new, new Item.Properties().stacksTo(1));

    DeferredItem<Item> ORDER_BELL = ITEMS.register("order_bell", () -> new OrderBellItem(ModBlocks.ORDER_BELL.get(), new Item.Properties()));
    DeferredItem<Item> RESTAURANT_CORE = ITEMS.register("restaurant_core", () -> new BlockItem(ModBlocks.RESTAURANT_CORE.get(), new Item.Properties()));
    DeferredItem<Item> CREATIVE_CRATE = ITEMS.register("creative_crate", () -> new BlockItem(ModBlocks.CREATIVE_CRATE.get(), new Item.Properties()));
}
