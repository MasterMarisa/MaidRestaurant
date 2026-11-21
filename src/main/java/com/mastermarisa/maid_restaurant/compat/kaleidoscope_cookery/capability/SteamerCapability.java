package com.mastermarisa.maid_restaurant.compat.kaleidoscope_cookery.capability;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.SteamerBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.SteamerBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.SteamerRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.capability.CookResult;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.MaidWorldView;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.uitls.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

public class SteamerCapability implements ICookCapability {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "steamer");

    public static void register() {
        CapabilityRegistry.register(new SteamerCapability());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return ModItems.STEAMER.get().getDefaultInstance(); }

    @Override
    public RecipeType<?> getRecipeType() { return ModRecipes.STEAMER_RECIPE; }

    @Override
    public List<ItemStack> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
        List<ItemStack> inputs = new ArrayList<>();
        SteamerRecipe recipe = (SteamerRecipe) node.getRecipe(LevelRecipeLookup.of(level));
        if (recipe != null) {
            Ingredient ingredient = recipe.getIngredient();
            ItemStack result = recipe.getResult();
            for (int i = 0; i < 4; i++) {
                if (level.getBlockEntity(pos.above(i)) instanceof SteamerBlockEntity be) {
                    for (int j = 0; j < be.getItems().size(); j++) {
                        ItemStack stack = be.getItems().get(i);
                        if (ingredient.test(stack)) {
                            inputs.add(stack);
                        } else if (ItemStack.isSameItem(result, stack)) {
                            inputs.add(ingredient.getItems()[0].copy());
                        }
                    }
                } else {
                    break;
                }
            }
        }
        return inputs;
    }

    @Override
    public boolean isValidWorkBlock(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SteamerBlockEntity be && be.hasHeatSource(level);
    }

    @Override
    public CookResult cookTick(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        List<SteamerBlockEntity> steamers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (level.getBlockEntity(pos.above(i)) instanceof SteamerBlockEntity be) {
                steamers.add(be);
            } else {
                break;
            }
        }
        if (steamers.isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        BlockPos top = steamers.get(steamers.size() - 1).getBlockPos();
        BlockState state = level.getBlockState(top);
        BlockState above = level.getBlockState(top.above());
        if (!state.getValue(SteamerBlock.HAS_LID) && !above.is(ModBlocks.STEAMER.get())) {
            level.setBlockAndUpdate(top, state.setValue(SteamerBlock.HAS_LID, true));
            maid.swing(InteractionHand.MAIN_HAND);
        }


        IItemHandler maidInv = maid.getAvailableInv(false);
        SteamerRecipe recipe = (SteamerRecipe) node.getRecipe(LevelRecipeLookup.of(level));
        if (recipe == null) {
            return CookResult.INTERRUPTED;
        }

        int required = node.calculateCount(new WorldContext(MaidWorldView.of(maid), LevelRecipeLookup.of(level)));
        if (required <= 0) {
            return CookResult.DONE;
        }

        int freeSlots = 0;
        int existedInput = 0;
        for (var be : steamers) {
            int size = be.getBlockState().getValue(SteamerBlock.HALF) ? 4 : 8;
            for (int i = 0; i < size; i++) {
                ItemStack stack = be.getItems().get(i);
                if (stack.isEmpty()) {
                    freeSlots++;
                    continue;
                }

                if (ItemStack.isSameItem(recipe.getResult(), stack)) {
                    if (ItemHandlerHelper.insertItem(maidInv, stack, true).isEmpty()) {
                        required--;
                        freeSlots++;
                        InvUtil.getItemToMaid(maid, removeItem(be, i));
                        maid.swing(InteractionHand.MAIN_HAND);
                        if (required <= 0) {
                            return CookResult.DONE;
                        }
                    }
                } else if (recipe.getIngredient().test(stack)) {
                    existedInput++;
                } else {
                    freeSlots++;
                    InvUtil.getItemToMaid(maid, removeItem(be, i));
                    maid.swing(InteractionHand.MAIN_HAND);
                }
            }
        }

        if (existedInput >= required) {
            return CookResult.PROGRESS;
        }

        int toExtract = Math.min(freeSlots, required - existedInput);
        List<ItemStack> inputs = InvUtil.extractFull(maidInv, toExtract, recipe.getIngredient(), false);
        if (inputs.isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        for (var be : steamers) {
            int size = be.getBlockState().getValue(SteamerBlock.HALF) ? 4 : 8;
            for (int i = 0; i < size; i++) {
                if (be.getItems().get(i).isEmpty()) {
                    be.getItems().set(i, split(inputs));
                    be.getCookingProgress()[i] = 0;
                    be.getCookingTime()[i] = recipe.getCookTick();
                    if (inputs.isEmpty()) {
                        be.refresh();
                        return CookResult.PROGRESS;
                    }
                }
            }
            be.refresh();
        }

        return CookResult.PROGRESS;
    }

    @Override
    public int getTickInterval() {
        return 40;
    }

    private static ItemStack removeItem(SteamerBlockEntity be, int index) {
        ItemStack stack = be.getItems().get(index).copyAndClear();
        be.getCookingTime()[index] = 0;
        be.getCookingProgress()[index] = 0;
        be.refresh();
        return stack;
    }

    private static ItemStack split(List<ItemStack> items) {
        if (items.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = items.get(0).split(1);
        if (items.get(0).isEmpty()) {
            items.remove(0);
        }
        return result;
    }
}
