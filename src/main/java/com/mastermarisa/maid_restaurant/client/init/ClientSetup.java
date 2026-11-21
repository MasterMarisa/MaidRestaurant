package com.mastermarisa.maid_restaurant.client.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.screen.ChefLicenseScreen;
import com.mastermarisa.maid_restaurant.client.gui.screen.RestaurantCoreScreen;
import com.mastermarisa.maid_restaurant.client.gui.screen.RestockOrderScreen;
import com.mastermarisa.maid_restaurant.client.gui.screen.WaiterLicenseScreen;
import com.mastermarisa.maid_restaurant.client.render.block.OrderBellBlockEntityRender;
import com.mastermarisa.maid_restaurant.init.ModBlocks;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.inventory.container.ChefLicenseContainer;
import com.mastermarisa.maid_restaurant.inventory.container.RestaurantCoreContainer;
import com.mastermarisa.maid_restaurant.inventory.container.RestockOrderContainer;
import com.mastermarisa.maid_restaurant.inventory.container.WaiterLicenseContainer;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.COOKING_GUIDE.get(), CookingGuideItem.HAS_RECIPE_PROPERTY, CookingGuideItem::getTexture));
    }

    /**
     * 1.21.1: {@link net.minecraft.client.gui.screens.MenuScreens#register} is private now, screens are registered
     * through the NeoForge mod bus event instead.
     */
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ChefLicenseContainer.TYPE, ChefLicenseScreen::new);
        event.register(WaiterLicenseContainer.TYPE, WaiterLicenseScreen::new);
        event.register(RestaurantCoreContainer.TYPE, RestaurantCoreScreen::new);
        event.register(RestockOrderContainer.TYPE, RestockOrderScreen::new);
    }

    @SubscribeEvent
    public static void onEntityRenderers(EntityRenderersEvent.RegisterRenderers evt) {
        evt.registerBlockEntityRenderer(ModBlocks.ORDER_BELL_BE.get(), OrderBellBlockEntityRender::new);
    }
}
