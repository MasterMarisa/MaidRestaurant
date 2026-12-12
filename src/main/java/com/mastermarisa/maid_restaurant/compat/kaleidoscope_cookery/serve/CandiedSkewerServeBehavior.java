package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.serve;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.CandiedSkewerBlock;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class CandiedSkewerServeBehavior implements IServeBehavior {
    public static final ResourceLocation ID = new ResourceLocation("kaleidoscope_cookery", "candied_skewer");

    public static void register() {
        ServeBehaviorRegistry.register(new CandiedSkewerServeBehavior());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public int getPriority() { return 1; }

    @Override
    public boolean isValidTarget(ServerLevel level, BlockPos pos, ItemStack dish) {
        if (!isSkewer(dish.getItem())) return false;

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CandiedSkewerBlock existing) {
            return matches(existing, dish.getItem()) && hasRoom(state, existing);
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
        if (!isSkewer(one.getItem())) return false;

        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof CandiedSkewerBlock existing) {
            if (!matches(existing, one.getItem()) || !hasRoom(state, existing)) return false;
            int count = state.getValue(existing.getCountProperty());
            level.setBlockAndUpdate(pos, state.setValue(existing.getCountProperty(), count + 1));
            playPlaceSound(level, pos, state);
            maid.swing(InteractionHand.MAIN_HAND);
            return true;
        }

        if (!state.canBeReplaced() || !level.getEntities(null, new AABB(pos)).isEmpty()) return false;

        boolean placed = maid.placeItemBlock(InteractionHand.MAIN_HAND, pos, placementFace(level, pos), one);
        if (placed) {
            maid.swing(InteractionHand.MAIN_HAND);
        }
        return placed;
    }

    private static Direction placementFace(ServerLevel level, BlockPos pos) {
        if (isSupport(level, pos.below())) {
            return Direction.UP;
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (isSupport(level, pos.relative(dir))) {
                return dir.getOpposite();
            }
        }
        return Direction.UP;
    }

    private static boolean isSupport(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isSkewer(Item item) {
        return item instanceof BlockItem blockItem && blockItem.getBlock() instanceof CandiedSkewerBlock;
    }

    private static boolean matches(CandiedSkewerBlock block, Item item) {
        return block.getItem().get() == item;
    }

    private static boolean hasRoom(BlockState state, CandiedSkewerBlock block) {
        return state.getValue(block.getCountProperty()) < block.getMaxCount();
    }

    private static void playPlaceSound(ServerLevel level, BlockPos pos, BlockState state) {
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
