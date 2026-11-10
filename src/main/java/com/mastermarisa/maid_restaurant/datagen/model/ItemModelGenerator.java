package com.mastermarisa.maid_restaurant.datagen.model;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.ForgeRegistries;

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
        singleTexture("restaurant_manual", mcLoc("item/generated"), "layer0", modLoc("item/restaurant_menu"));
        //singleTexture("restock_order", mcLoc("item/generated"), "layer0", modLoc("item/cooking_guide"));

        withExistingParent("order_bell", modLoc("block/order_bell"));
        withExistingParent("creative_crate", modLoc("block/creative_crate"));
        withExistingParent("restaurant_core", modLoc("block/restaurant_core"));

        ResourceLocation cookingGuide = ForgeRegistries.ITEMS.getKey(ModItems.COOKING_GUIDE.get());
        if (cookingGuide != null) {
            ItemModelBuilder noRecipe = basicItem(MaidRestaurant.modLoc("cooking_guide_no_recipe"));
            ItemModelBuilder hasRecipe = basicItem(MaidRestaurant.modLoc("cooking_guide_has_recipe"));
            getBuilder(cookingGuide.toString())
                    .override().model(noRecipe).predicate(CookingGuideItem.HAS_RECIPE_PROPERTY, 0.0F).end()
                    .override().model(hasRecipe).predicate(CookingGuideItem.HAS_RECIPE_PROPERTY, 1.0F).end();
        }
    }
}
