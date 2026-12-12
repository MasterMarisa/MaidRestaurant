package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.CuboidZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSpace;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import com.mastermarisa.maid_restaurant.data.zone.PointsetZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSelection;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneStorage;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSummary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

import java.util.Iterator;
import java.util.List;

public final class ZoneSelectionHandler {
    private static final double MAX_CORNER_DISTANCE_SQR = 102400.0;

    private ZoneSelectionHandler() {
    }

    public static void start(ServerPlayer player, ItemStack stack, ZoneSlot slot, boolean pointset) {
        if (!(stack.getItem() instanceof IZoneHolder holder) || !holder.supportsZone(slot)) {
            return;
        }
        ZoneSelection.start(stack, slot, pointset);
        actionBar(player, Component.translatable(pointset
                ? "message.maid_restaurant.selecting_pointset"
                : "message.maid_restaurant.selecting_cuboid"));
    }

    public static InteractionResult onUseBlock(ItemStack stack, UseOnContext context) {
        if (context.getHand() != InteractionHand.MAIN_HAND || !ZoneSelection.isSelecting(stack)) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (player.isShiftKeyDown()) {
            cancel(player, stack);
            return InteractionResult.SUCCESS;
        }

        BlockPos pos = clickedPos(context);
        if (ZoneSelection.isPointset(stack)) {
            boolean added = ZoneSelection.togglePoint(stack, pos);
            actionBar(player, Component.translatable(added
                    ? "message.maid_restaurant.point_added"
                    : "message.maid_restaurant.point_removed", ZoneSelection.getPoints(stack).size()));
            return InteractionResult.SUCCESS;
        }

        BlockPos corner = ZoneSelection.getCorner(stack);
        if (corner == null) {
            ZoneSelection.setCorner(stack, pos);
            actionBar(player, Component.translatable("message.maid_restaurant.corner_set"));
            return InteractionResult.SUCCESS;
        }
        if (corner.equals(pos)) {
            ZoneSelection.clearCorner(stack);
            actionBar(player, Component.translatable("message.maid_restaurant.vertex_overlap"));
            return InteractionResult.SUCCESS;
        }
        if (corner.distSqr(pos) > MAX_CORNER_DISTANCE_SQR) {
            ZoneSelection.clearCorner(stack);
            actionBar(player, Component.translatable("message.maid_restaurant.selection_too_large"));
            return InteractionResult.SUCCESS;
        }

        finish(player, stack, new CuboidZone(corner, pos));
        return InteractionResult.SUCCESS;
    }

    public static void onUseAir(ItemStack stack, Player player) {
        if (!ZoneSelection.isSelecting(stack)) {
            return;
        }
        if (player.isShiftKeyDown()) {
            cancel(player, stack);
            return;
        }
        if (!ZoneSelection.isPointset(stack)) {
            actionBar(player, Component.translatable("message.maid_restaurant.cuboid_needs_blocks"));
            return;
        }

        List<BlockPos> points = ZoneSelection.getPoints(stack);
        if (points.isEmpty()) {
            cancel(player, stack);
            return;
        }
        PointsetZone zone = new PointsetZone();
        points.forEach(zone::add);
        finish(player, stack, zone);
    }

    public static void finish(Player player, ItemStack stack, AbstractZone zone) {
        if (zone.getZoneSpace() == ZoneSpace.WORLD) {
            Iterator<BlockPos> iterator = zone.iterator();
            if (iterator.hasNext()) {
                zone.withSpace(SpaceSupport.detectSpace(player.level(), iterator.next()));
            }
        }
        ZoneSlot slot = ZoneSelection.getTarget(stack);
        if (slot != null) {
            ZoneStorage.set(stack, slot, zone);
        }
        ZoneSelection.cancel(stack);
        actionBar(player, Component.translatable("message.maid_restaurant.selection_finished", ZoneSummary.fullSummary(zone)));
    }

    public static void cancel(Player player, ItemStack stack) {
        ZoneSelection.cancel(stack);
        actionBar(player, Component.translatable("message.maid_restaurant.selection_cancelled"));
    }

    private static BlockPos clickedPos(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Direction direction = context.getClickedFace();
        return direction == Direction.UP || direction == Direction.DOWN ? pos.relative(direction) : pos;
    }

    private static void actionBar(Player player, Component message) {
        player.displayClientMessage(message, true);
    }
}
