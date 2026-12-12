package com.mastermarisa.maid_restaurant.compat.farmersdelight.cook;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.CookResult;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.CountedItem;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.utils.IngredientUtil;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.registry.ModItems;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import java.util.ArrayList;
import java.util.List;

public class CuttingBoardCapability implements ICookCapability {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("farmersdelight", "cutting_board");

    public static void register() {
        CookCapabilityRegistry.register(new CuttingBoardCapability());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return ModItems.CUTTING_BOARD.get().getDefaultInstance(); }

    @Override
    public RecipeType<?> getRecipeType() { return ModRecipeTypes.CUTTING.get(); }

    @Override
    public List<Ingredient> getRequiredIngredients(Recipe<?> recipe) {
        List<Ingredient> ingredients = new ArrayList<>(ICookCapability.super.getRequiredIngredients(recipe));
        Ingredient tool = ((CuttingBoardRecipe) recipe).getTool();
        if (!tool.isEmpty()) {
            ingredients.add(tool);
        }
        return ingredients;
    }

    @Override
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, RegistryAccess registries) {
        if (IngredientUtil.equals(stack.getIngredient(), ((CuttingBoardRecipe) recipe).getTool())) {
            return 1;
        }
        return ICookCapability.super.getIngredientCount(recipe, output, stack, registries);
    }

    @Override
    public List<CountedItem> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
        if (level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board) {
            ItemStack stored = board.getStoredItem();
            if (!stored.isEmpty()) {
                return List.of(CountedItem.of(stored));
            }
        }
        return List.of();
    }

    @Override
    public boolean isValidWorkBlock(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board && !board.isItemCarvingBoard();
    }

    @Override
    public CookResult cookTick(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        if (!(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board) || board.isItemCarvingBoard()) {
            return CookResult.INTERRUPTED;
        }

        if (!(node.getRecipe(LevelRecipeLookup.of(level)) instanceof CuttingBoardRecipe recipe)) {
            return CookResult.INTERRUPTED;
        }

        WorldContext world = WorldContext.of(maid, level);
        if (node.isFinished(world)) {
            return CookResult.DONE;
        }

        List<Ingredient> inputs = recipe.getIngredients();
        if (inputs.isEmpty() || inputs.get(0).isEmpty()) {
            return CookResult.INTERRUPTED;
        }
        Ingredient input = inputs.get(0);
        IItemHandler maidInv = maid.getAvailableInv(false);

        ItemStack stored = board.getStoredItem();
        if (!stored.isEmpty() && !input.test(stored)) {
            InvUtil.getItemToMaid(maid, board.removeItem());
            maid.swing(InteractionHand.MAIN_HAND);
            return CookResult.PROGRESS;
        }

        if (stored.isEmpty()) {
            return putIngredient(level, maid, maidInv, board, input);
        }

        return cut(level, maid, maidInv, board, recipe, node);
    }

    private static CookResult putIngredient(ServerLevel level, EntityMaid maid, IItemHandler maidInv,
                                            CuttingBoardBlockEntity board, Ingredient input) {
        List<ItemStack> taken = InvUtil.extractFull(maidInv, 1, input, false);
        if (taken.isEmpty()) {
            return CookResult.INTERRUPTED;
        }

        ItemStack leftover = board.addItem(taken.get(0));
        if (!leftover.isEmpty()) {
            InvUtil.getItemToMaid(maid, leftover);
            return CookResult.INTERRUPTED;
        }

        maid.swing(InteractionHand.MAIN_HAND);
        return CookResult.PROGRESS;
    }

    private static CookResult cut(ServerLevel level, EntityMaid maid, IItemHandler maidInv,
                                  CuttingBoardBlockEntity board, CuttingBoardRecipe recipe, RecipeNode node) {
        Ingredient toolIngredient = recipe.getTool();
        ItemStack tool = ItemStack.EMPTY;
        boolean borrowedTool = false;
        if (!toolIngredient.isEmpty()) {
            tool = maid.getMainHandItem();
            if (!toolIngredient.test(tool)) {
                int slot = InvUtil.findSlot(maidInv, toolIngredient);
                if (slot < 0) {
                    return CookResult.INTERRUPTED;
                }
                tool = maidInv.extractItem(slot, 1, false);
                if (tool.isEmpty()) {
                    return CookResult.INTERRUPTED;
                }
                borrowedTool = true;
            }
        }

        ItemStack stored = board.getStoredItem();
        List<ItemStack> results = rollResults(level, board, recipe, tool);

        for (ItemStack result : results) {
            InvUtil.getItemToMaid(maid, result);
        }

        if (!tool.isEmpty()) {
            tool.hurtAndBreak(1, level, maid, item -> { });
        }

        board.spawnCuttingParticles(level, board.getBlockPos(), stored);
        SoundEvent sound = recipe.getSoundEvent().orElse(null);
        if (sound != null) {
            board.playProcessingSound(sound, tool, stored);
        }
        board.getInventory().extractItem(0, 1, false);

        if (borrowedTool && !tool.isEmpty()) {
            InvUtil.getItemToMaid(maid, tool);
        }

        maid.swing(InteractionHand.MAIN_HAND);

        return node.isFinished(WorldContext.of(maid, level)) ? CookResult.DONE : CookResult.PROGRESS;
    }

    private static List<ItemStack> rollResults(ServerLevel level, CuttingBoardBlockEntity board,
                                               CuttingBoardRecipe recipe, ItemStack tool) {
        RecipeWrapper wrapper = new RecipeWrapper((IItemHandlerModifiable) board.getInventory());
        Holder<Enchantment> fortuneEnchantment = level.registryAccess().holderOrThrow(Enchantments.FORTUNE);
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(fortuneEnchantment, tool);
        return recipe.rollResults(level.random, fortune, wrapper);
    }

    @Override
    public int getTickInterval() {
        return 10;
    }
}
