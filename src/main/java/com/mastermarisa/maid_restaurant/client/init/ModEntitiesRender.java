package com.mastermarisa.maid_restaurant.client.init;

import com.mastermarisa.maid_restaurant.client.model.OrderBellModel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
        value = {Dist.CLIENT}
)
public class ModEntitiesRender {
    public ModEntitiesRender() {
    }

    @SubscribeEvent
    public static void onEntityRenderers(EntityRenderersEvent.RegisterRenderers evt) {

    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(OrderBellModel.LAYER_LOCATION, OrderBellModel::createBodyLayer);
    }
}
