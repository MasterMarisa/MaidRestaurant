package com.mastermarisa.maid_restaurant.client.render;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.blockentity.OrderBellBlockEntity;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.CuboidZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSelection;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneStorage;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.ChefLicenseItem;
import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import com.mastermarisa.maid_restaurant.item.ServingTargets;
import com.mastermarisa.maid_restaurant.utils.ClientUtil;
import com.mastermarisa.maid_restaurant.utils.RenderUtil;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import javax.annotation.Nullable;
import java.util.List;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = MaidRestaurant.MOD_ID, value = Dist.CLIENT)
public final class HeldItemOverlayRenderer {
    private static final ResourceLocation EMPTY_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    private static final float[] BLUE = new float[]{139 / 255F, 193 / 255F, 250 / 255F, 1};
    private static final float[] ORANGE = new float[]{221 / 255F, 120 / 255F, 41 / 255F, 1};
    private static final float[] GREEN = new float[]{118 / 255F, 208 / 255F, 137 / 255F, 1};
    private static final float[] PURPLE = new float[]{181 / 255F, 143 / 255F, 242 / 255F, 1};

    private static final ZoneSlot[] LICENSE_SLOTS = {ZoneSlot.WORK, ZoneSlot.STORAGE, ZoneSlot.PREP};
    private static final float[][] LICENSE_COLORS = new float[][]{BLUE, ORANGE, GREEN};
    private static final ZoneSlot[] RESTOCK_SLOTS = {ZoneSlot.AREA};
    private static final float[][] RESTOCK_COLORS = new float[][]{PURPLE};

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

        if (held.getItem() instanceof ChefLicenseItem) {
            renderZoneHolder(poseStack, consumer, cameraOffset, held, cursor, LICENSE_SLOTS, LICENSE_COLORS);
        } else if (held.getItem() instanceof RestockOrderItem) {
            renderZoneHolder(poseStack, consumer, cameraOffset, held, cursor, RESTOCK_SLOTS, RESTOCK_COLORS);
        } else if (held.is(ModItems.ORDER_BELL.get())) {
            renderOrderBell(poseStack, consumer, cameraOffset, held, level, cursor);
        } else if (held.is(ModItems.PORTABLE_MENU.get())) {
            renderPortableMenu(poseStack, consumer, cameraOffset, held, level, cursor);
        }
    }

    private static void renderZoneHolder(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                         ItemStack held, @Nullable BlockPos cursor,
                                         ZoneSlot[] slots, float[][] colors) {
        boolean selecting = ZoneSelection.isSelecting(held);
        ZoneSlot target = selecting ? ZoneSelection.getTarget(held) : null;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == target) {
                continue;
            }
            drawZone(poseStack, consumer, cameraOffset, ZoneStorage.get(held, slots[i]), colors[i]);
        }
        if (selecting) {
            renderSelection(poseStack, consumer, cameraOffset, held, cursor, selectionColor(target, slots, colors));
        }
    }

    private static float[] selectionColor(@Nullable ZoneSlot target, ZoneSlot[] slots, float[][] colors) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == target) {
                return colors[i];
            }
        }
        return BLUE;
    }

    private static void renderSelection(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                        ItemStack held, @Nullable BlockPos cursor, float[] color) {
        if (ZoneSelection.isPointset(held)) {
            for (BlockPos pos : ZoneSelection.getPoints(held)) {
                RenderUtil.renderThickAABB(poseStack, consumer, new AABB(pos).move(cameraOffset), THICKNESS, color);
            }
            drawSelector(poseStack, consumer, cameraOffset, cursor, color);
            return;
        }

        BlockPos corner = ZoneSelection.getCorner(held);
        if (corner != null) {
            Vec3 from = corner.getCenter();
            Vec3 to = cursor == null ? from : DRAG_CACHE.lerpTo(cursor.getCenter(), LERP_SPEED);
            RenderUtil.renderThickAABB(poseStack, consumer, around(from, to).move(cameraOffset), THICKNESS, color);
            return;
        }
        drawSelector(poseStack, consumer, cameraOffset, cursor, color);
    }

    private static void drawZone(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraOffset,
                                 @Nullable AbstractZone zone, float[] color) {
        if (zone == null) {
            return;
        }
        if (zone instanceof CuboidZone cuboid) {
            RenderUtil.renderThickAABB(poseStack, consumer,
                    fromTo(cuboid.getMin(), cuboid.getMax()).move(cameraOffset), THICKNESS, color);
            return;
        }
        for (BlockPos pos : zone) {
            RenderUtil.renderThickAABB(poseStack, consumer, new AABB(pos).move(cameraOffset), THICKNESS, color);
        }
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
