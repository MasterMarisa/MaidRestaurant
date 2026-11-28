package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.blockentity.OrderBellBlockEntity;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class OrderBellItem extends BlockItem {
    public OrderBellItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || player.isSecondaryUseActive()) {
            return super.useOn(context);
        }
        if (context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockPos pos = context.getClickedPos();
        Direction direction = context.getClickedFace();
        if (direction == Direction.UP || direction == Direction.DOWN) {
            pos = pos.relative(direction);
        }

        List<ServingRequest.Target> targets = ServingTargets.get(stack);
        boolean removed = false;
        for (int i = 0; i < targets.size(); i++) {
            ServingRequest.Target target = targets.get(i);
            if (target.pos().equals(pos)) {
                targets.remove(i);
                removed = true;
                break;
            }
        }
        if (!removed) {
            targets.add(new ServingRequest.Target(pos, ServingRequest.Target.kindAt(level, pos)));
        }
        ServingTargets.set(stack, targets);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        if (level.getBlockEntity(pos) instanceof OrderBellBlockEntity be) {
            be.setTargets(ServingTargets.get(stack));
        }
        ServingTargets.remove(stack);

        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide() || isSelected || level.getGameTime() % 7 != 0) {
            return;
        }
        ServingTargets.remove(stack);
    }
}
