package com.mastermarisa.maid_restaurant.client.render;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.uitls.ClientUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = MaidRestaurant.MOD_ID, value = Dist.CLIENT)
public class BindingRender {
    private static final ResourceLocation EMPTY_TEXTURE = MaidRestaurant.modLoc("textures/white.png");
    private static BlockPos cache = null;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            if (player == null || mc.level == null) {
                return;
            }

            PoseStack poseStack = event.getPoseStack();
            MultiBufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entitySolid(EMPTY_TEXTURE));
            Vec3 position = event.getCamera().getPosition().reverse();

            BlockPos target = ClientUtil.getTargetedBlock();
            if (target != null) {
                cache = target;
            }

            CuboidZoneRenderer.render(poseStack, consumer, position, target);
            PointsetZoneRenderer.render(poseStack, consumer, position, target);
            OrderBellRender.render(poseStack, consumer, position, target);
            PortableMenuRender.render(poseStack, consumer, position, target);
            ExclusiveMenuRender.render(poseStack, consumer, position, target);
        }
    }
}
