package com.mastermarisa.maid_restaurant.client.render;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.blockentity.OrderBellBlockEntity;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.data.zone.CuboidZone;
import com.mastermarisa.maid_restaurant.data.zone.PointsetZone;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.CuboidZoneDefinitionItem;
import com.mastermarisa.maid_restaurant.item.ServingTargets;
import com.mastermarisa.maid_restaurant.item.ZoneDefinitionItem;
import com.mastermarisa.maid_restaurant.uitls.ClientUtil;
import com.mastermarisa.maid_restaurant.uitls.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID, value = Dist.CLIENT)
public final class HeldItemOverlayRenderer {
    private static final ResourceLocation EMPTY_TEXTURE = MaidRestaurant.modLoc("textures/white.png");

    private static final float[] BLUE = new float[]{139 / 255F, 193 / 255F, 250 / 255F, 1};
    private static final float[] ORANGE = new float[]{221 / 255F, 120 / 255F, 41 / 255F, 1};

    private static final float THICKNESS = 0.075F;
    private static final double LERP_SPEED = 0.2;

    private static final Vec3CacheHolder SELECTOR_CACHE = new Vec3CacheHolder();
    private static final Vec3CacheHolder DRAG_CACHE = new Vec3CacheHolder();

    private HeldItemOverlayRenderer() {
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) {
            return;
        }

        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        VertexConsumer consumer = mc.renderBuffers().bufferSource()
                .getBuffer(RenderType.entitySolid(EMPTY_TEXTURE));
        Vec3 cameraOffset = event.getCamera().getPosition().reverse();
        BlockPos cursor = ClientUtil.getTargetedBlock();

        if (held.is(ModItems.CUBOID_ZONE_DEFINITION.get())) {
            renderCuboid(poseStack, consumer, cameraOffset, held, cursor);
        } else if (held.is(ModItems.POINTSET_ZONE_DEFINITION.get())) {
            renderPointset(poseStack, consumer, cameraOffset, held, cursor);
        } else if (held.is(ModItems.ORDER_BELL.get())) {
            renderOrderBell(poseStack, consumer, cameraOffset, held, level, cursor);
        } else if (held.is(ModItems.PORTABLE_MENU.get())) {
            renderPortableMenu(poseStack, consumer, cameraOffset, held, level, cursor);
        }
    }

    private static void renderCuboid(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                     ItemStack held, @Nullable BlockPos cursor) {
        BlockPos corner = CuboidZoneDefinitionItem.getTempVertex(held);
        if (corner != null) {
            Vec3 from = corner.getCenter();
            Vec3 to = cursor == null ? from : DRAG_CACHE.lerpTo(cursor.getCenter(), LERP_SPEED);
            RenderUtil.renderThickAABB(poseStack, consumer, around(from, to).move(cameraOffset), THICKNESS, BLUE);
            return;
        }

        CuboidZone zone = (CuboidZone) ZoneDefinitionItem.getZone(held);
        if (zone != null) {
            RenderUtil.renderThickAABB(poseStack, consumer,
                    fromTo(zone.getMin(), zone.getMax()).move(cameraOffset), THICKNESS, BLUE);
            return;
        }

        drawSelector(poseStack, consumer, cameraOffset, cursor, BLUE);
    }

    private static void renderPointset(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                       ItemStack held, @Nullable BlockPos cursor) {
        PointsetZone zone = (PointsetZone) ZoneDefinitionItem.getZone(held);
        if (zone != null) {
            for (BlockPos pos : zone) {
                RenderUtil.renderThickAABB(poseStack, consumer, new AABB(pos).move(cameraOffset), THICKNESS, BLUE);
            }
        }

        drawSelector(poseStack, consumer, cameraOffset, cursor, BLUE);
    }

    private static void renderOrderBell(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                        ItemStack held, Level level, @Nullable BlockPos cursor) {
        BlockPos selected = ClientUtil.selectedBlock();
        if (selected != null && level.getBlockEntity(selected) instanceof OrderBellBlockEntity bell) {
            drawTargets(poseStack, consumer, cameraOffset, bell.getTargets());
            return;
        }

        drawTargets(poseStack, consumer, cameraOffset, ServingTargets.get(held));
        drawSelector(poseStack, consumer, cameraOffset, cursor, colorAt(level, cursor));
    }

    private static void renderPortableMenu(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                           ItemStack held, Level level, @Nullable BlockPos cursor) {
        drawTargets(poseStack, consumer, cameraOffset, ServingTargets.get(held));
        drawSelector(poseStack, consumer, cameraOffset, cursor, colorAt(level, cursor));
    }

    private static void drawTargets(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                    List<ServingRequest.Target> targets) {
        for (ServingRequest.Target target : targets) {
            RenderUtil.renderThickAABB(poseStack, consumer,
                    new AABB(target.pos()).move(cameraOffset), THICKNESS, colorOf(target.type()));
        }
    }

    private static void drawSelector(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                     @Nullable BlockPos cursor, float[] color) {
        if (cursor == null) {
            return;
        }
        Vec3 center = SELECTOR_CACHE.lerpTo(cursor.getCenter(), LERP_SPEED);
        RenderUtil.renderThickAABB(poseStack, consumer, cube(center).move(cameraOffset), THICKNESS, color);
    }

    private static float[] colorOf(ServingRequest.Kind kind) {
        return kind == ServingRequest.Kind.STORAGE ? BLUE : ORANGE;
    }

    private static float[] colorAt(Level level, @Nullable BlockPos pos) {
        return pos == null ? ORANGE : colorOf(ServingRequest.Target.kindAt(level, pos));
    }

    private static AABB cube(Vec3 center) {
        return new AABB(center.x - 0.5, center.y - 0.5, center.z - 0.5,
                center.x + 0.5, center.y + 0.5, center.z + 0.5);
    }

    private static AABB around(Vec3 from, Vec3 to) {
        return new AABB(
                Math.min(from.x, to.x) - 0.5,
                Math.min(from.y, to.y) - 0.5,
                Math.min(from.z, to.z) - 0.5,
                Math.max(from.x, to.x) + 0.5,
                Math.max(from.y, to.y) + 0.5,
                Math.max(from.z, to.z) + 0.5
        );
    }

    private static AABB fromTo(BlockPos from, BlockPos to) {
        return new AABB(
                Math.min(from.getX(), to.getX()),
                Math.min(from.getY(), to.getY()),
                Math.min(from.getZ(), to.getZ()),
                Math.max(from.getX(), to.getX()) + 1,
                Math.max(from.getY(), to.getY()) + 1,
                Math.max(from.getZ(), to.getZ()) + 1
        );
    }
}
