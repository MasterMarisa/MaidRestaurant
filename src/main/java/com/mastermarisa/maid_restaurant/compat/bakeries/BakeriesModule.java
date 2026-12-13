package com.mastermarisa.maid_restaurant.compat.bakeries;

import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.BlenderCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.DoughCraftingTableCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.FermentationBoxCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.FlourSieveCapability;
import com.mastermarisa.maid_restaurant.compat.bakeries.cook.OvenCapability;
import com.mastermarisa.maid_restaurant.init.registry.CompatRegistrar;

@RestaurantExtension(mods = "bakeries")
public class BakeriesModule implements ICompatModule {
    @Override
    public void registerCookCapabilities() {
        CompatRegistrar.cook("bakeries:dough_crafting_table", DoughCraftingTableCapability::new);
        CompatRegistrar.cook("bakeries:flour_sieve", FlourSieveCapability::new);
        CompatRegistrar.cook("bakeries:blender", BlenderCapability::new);
        CompatRegistrar.cook("bakeries:fermentation_box", FermentationBoxCapability::new);
        CompatRegistrar.cook("bakeries:oven", OvenCapability::new);
    }
}
