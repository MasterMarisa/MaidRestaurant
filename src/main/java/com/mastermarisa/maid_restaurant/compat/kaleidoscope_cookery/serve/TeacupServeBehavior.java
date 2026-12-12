package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.ysbbbbbb.kaleidoscopecookery.block.drink.EmptyCupBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.block.drink.TeacupBlock;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class TeacupServeBehavior implements IServeBehavior {
    public static final ResourceLocation ID = new ResourceLocation("kaleidoscope_cookery", "teacup");

    public static void register() {
        ServeBehaviorRegistry.register(new TeacupServeBehavior());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public int getPriority() { return 1; }

    @Override
    public boolean isValidTarget(ServerLevel level, BlockPos pos, ItemStack dish) {
        if (!(dish.getItem() instanceof BlockItem blockItem)) return false;
        if (!(blockItem.getBlock() instanceof TeacupBlock teacup)) return false;

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof TeacupBlock existing) {
            return existing.asItem() == dish.getItem() && hasRoom(state, existing);
        }
        if (state.getBlock() instanceof EmptyCupBlock) {
            return state.getValue(EmptyCupBlock.CUP_COUNT) < teacup.getMaxCount();
        }
        return state.canBeReplaced() && level.getEntities(null, new AABB(pos)).isEmpty();
    }

    @Override
    public int serve(ServerLevel level, EntityMaid maid, BlockPos pos, Ingredient dish, int amount) {
        int served = 0;
        while (served < amount) {
            List<ItemStack> taken = InvUtil.extractFull(maid.getAvailableInv(false), 1, dish, false);
            if (taken.isEmpty()) break;

            ItemStack one = taken.get(0);
            if (!serveOne(level, maid, pos, one)) {
                InvUtil.getItemToMaid(maid, one);
                break;
            }
            served++;
        }
        return served;
    }

    private static boolean serveOne(ServerLevel level, EntityMaid maid, BlockPos pos, ItemStack one) {
        if (!(one.getItem() instanceof BlockItem blockItem)) return false;
        if (!(blockItem.getBlock() instanceof TeacupBlock teacup)) return false;

        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof TeacupBlock existing) {
            if (existing.asItem() != one.getItem() || !hasRoom(state, existing)) return false;
            int cup = state.getValue(existing.getCupCountProperty());
            int tea = state.getValue(existing.getTeaCountProperty());
            level.setBlockAndUpdate(pos, state
                    .setValue(existing.getCupCountProperty(), cup + 1)
                    .setValue(existing.getTeaCountProperty(), tea + 1));
            playPlaceSound(level, pos, state);
            maid.swing(InteractionHand.MAIN_HAND);
            return true;
        }

        if (state.getBlock() instanceof EmptyCupBlock) {
            int cup = state.getValue(EmptyCupBlock.CUP_COUNT);
            if (cup >= teacup.getMaxCount()) return false;
            level.setBlockAndUpdate(pos, teacup.defaultBlockState()
                    .setValue(teacup.getCupCountProperty(), cup + 1)
                    .setValue(teacup.getTeaCountProperty(), 1)
                    .setValue(HorizontalDirectionalBlock.FACING, state.getValue(HorizontalDirectionalBlock.FACING)));
            playPlaceSound(level, pos, state);
            maid.swing(InteractionHand.MAIN_HAND);
            return true;
        }

        if (!state.canBeReplaced() || !level.getEntities(null, new AABB(pos)).isEmpty()) return false;
        Direction dir = PosUtil.getHorizontalDirection(
                pos.getX() - maid.getX(), pos.getZ() - maid.getZ());
        boolean placed = maid.placeItemBlock(InteractionHand.MAIN_HAND, pos, dir, one);
        if (placed) {
            maid.swing(InteractionHand.MAIN_HAND);
        }
        return placed;
    }

    private static boolean hasRoom(BlockState state, TeacupBlock block) {
        return state.getValue(block.getCupCountProperty()) < block.getMaxCount()
                && state.getValue(block.getTeaCountProperty()) < block.getMaxCount();
    }

    private static void playPlaceSound(ServerLevel level, BlockPos pos, BlockState state) {
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
