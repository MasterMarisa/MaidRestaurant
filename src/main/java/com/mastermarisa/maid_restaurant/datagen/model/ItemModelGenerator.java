package com.mastermarisa.maid_restaurant.datagen.model;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.minecraft.core.registries.BuiltInRegistries;

public class ItemModelGenerator extends ItemModelProvider {
    public ItemModelGenerator(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, MaidRestaurant.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        basicItem(ModItems.CHEF_LICENSE.get());
        basicItem(ModItems.WAITER_LICENSE.get());
        basicItem(ModItems.CUBOID_ZONE_DEFINITION.get());
        basicItem(ModItems.POINTSET_ZONE_DEFINITION.get());
        basicItem(ModItems.UNBOUND_MENU.get());
        basicItem(ModItems.PORTABLE_MENU.get());
        basicItem(ModItems.BELL_MENU.get());
        basicItem(ModItems.EXCLUSIVE_MENU.get());
        basicItem(ModItems.RESTAURANT_MANUAL.get());
        basicItem(ModItems.RESTOCK_ORDER.get());

        withExistingParent("order_bell", modLoc("block/order_bell"));
        withExistingParent("creative_crate", modLoc("block/creative_crate"));
        withExistingParent("restaurant_core", modLoc("block/restaurant_core"));

        ResourceLocation cookingGuide = BuiltInRegistries.ITEM.getKey(ModItems.COOKING_GUIDE.get());
        if (cookingGuide != null) {
            ItemModelBuilder noRecipe = basicItem(MaidRestaurant.modLoc("cooking_guide_no_recipe"));
            ItemModelBuilder hasRecipe = basicItem(MaidRestaurant.modLoc("cooking_guide_has_recipe"));
            getBuilder(cookingGuide.toString())
                    .override().model(noRecipe).predicate(CookingGuideItem.HAS_RECIPE_PROPERTY, 0.0F).end()
                    .override().model(hasRecipe).predicate(CookingGuideItem.HAS_RECIPE_PROPERTY, 1.0F).end();
        }
    }
}
