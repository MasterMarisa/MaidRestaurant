package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.item.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public interface ModItems {
    DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MaidRestaurant.MOD_ID);

    RegistryObject<Item> COOKING_GUIDE = ITEMS.register("cooking_guide", () -> new CookingGuideItem(new Item.Properties()));
    RegistryObject<Item> CHEF_LICENSE = ITEMS.register("chef_license", () -> new ChefLicenseItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> WAITER_LICENSE = ITEMS.register("waiter_license", () -> new WaiterLicenseItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> CUBOID_ZONE_DEFINITION = ITEMS.register("cuboid_zone_definition", () -> new CuboidZoneDefinitionItem(new Item.Properties()));
    RegistryObject<Item> POINTSET_ZONE_DEFINITION = ITEMS.register("pointset_zone_definition", () -> new PointsetZoneDefinitionItem(new Item.Properties()));
    RegistryObject<Item> UNBOUND_MENU = ITEMS.register("unbound_menu", () -> new UnboundMenuItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> PORTABLE_MENU = ITEMS.register("portable_menu", () -> new PortableMenuItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> BELL_MENU = ITEMS.register("bell_menu", () -> new BellMenuItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> EXCLUSIVE_MENU = ITEMS.register("exclusive_menu", () -> new ExclusiveMenuItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> RESTAURANT_MANUAL = ITEMS.register("restaurant_manual", () -> new RestaurantManualItem(new Item.Properties().stacksTo(1)));
    RegistryObject<Item> RESTOCK_ORDER = ITEMS.register("restock_order", () -> new RestockOrderItem(new Item.Properties().stacksTo(1)));

    RegistryObject<Item> ORDER_BELL = ITEMS.register("order_bell", () -> new OrderBellItem(ModBlocks.ORDER_BELL.get(), new Item.Properties()));
    RegistryObject<Item> RESTAURANT_CORE = ITEMS.register("restaurant_core", () -> new BlockItem(ModBlocks.RESTAURANT_CORE.get(), new Item.Properties()));
    RegistryObject<Item> CREATIVE_CRATE = ITEMS.register("creative_crate", () -> new BlockItem(ModBlocks.CREATIVE_CRATE.get(), new Item.Properties()));
}
