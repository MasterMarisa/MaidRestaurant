package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.data.zone.CuboidZone;
import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class CuboidZoneDefinitionItem extends ZoneDefinitionItem {
    private static final String TAG_TEMP_VERTEX = "temp_vertex";

    public CuboidZoneDefinitionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.FAIL;
        if (context.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.FAIL;

        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Direction direction = context.getClickedFace();
        if (direction == Direction.UP || direction == Direction.DOWN) {
            pos = pos.relative(direction);
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockPos tempVertex = getTempVertex(stack);
        if (tempVertex == null) {
            setTempVertex(stack, pos);
            return InteractionResult.SUCCESS;
        }

        if (tempVertex.equals(pos)) {
            clearTempVertex(stack);
            player.sendSystemMessage(Component.translatable("message.maid_restaurant.vertex_overlap").withStyle(net.minecraft.ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }

        if (tempVertex.distSqr(pos) > 102400) {
            clearTempVertex(stack);
            player.sendSystemMessage(Component.translatable("message.maid_restaurant.selection_too_large").withStyle(net.minecraft.ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }

        CuboidZone zone = new CuboidZone(tempVertex, pos);
        setZone(stack, zone);
        clearTempVertex(stack);
        return InteractionResult.SUCCESS;
    }


    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Nullable
    public static BlockPos getTempVertex(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        if (tag.contains(TAG_TEMP_VERTEX)) {
            return BlockPos.of(tag.getLong(TAG_TEMP_VERTEX));
        }
        return null;
    }

    private static void setTempVertex(ItemStack itemStack, BlockPos pos) {
        CompoundTag tag = ItemData.get(itemStack);
        tag.putLong(TAG_TEMP_VERTEX, pos.asLong());
        ItemData.save(itemStack, tag);
    }

    private static void clearTempVertex(ItemStack itemStack) {
        if (!ItemData.has(itemStack)) {
            return;
        }
        CompoundTag tag = ItemData.get(itemStack);
        tag.remove(TAG_TEMP_VERTEX);
        ItemData.save(itemStack, tag);
    }
}
