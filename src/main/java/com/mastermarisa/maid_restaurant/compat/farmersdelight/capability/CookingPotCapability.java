package com.mastermarisa.maid_restaurant.compat.farmersdelight.capability;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.capability.CookResult;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.MaidWorldView;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.uitls.IngredientUtil;
import com.mastermarisa.maid_restaurant.uitls.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModItems;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CookingPotCapability implements ICookCapability {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("farmersdelight", "cooking_pot");
    private static final Map<Item, Ingredient> CONTAINER_INGREDIENTS = new ConcurrentHashMap<>();

    public static void register() {
        CapabilityRegistry.register(new CookingPotCapability());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return ModItems.COOKING_POT.get().getDefaultInstance(); }

    @Override
    public RecipeType<?> getRecipeType() { return ModRecipeTypes.COOKING.get(); }

    @Override
    public List<Ingredient> getRequiredIngredients(Recipe<?> recipe) {
        List<Ingredient> ingredients = new ArrayList<>(ICookCapability.super.getRequiredIngredients(recipe));
        ItemStack container = ((CookingPotRecipe) recipe).getOutputContainer();
        if (!container.isEmpty()) {
            ingredients.add(CONTAINER_INGREDIENTS.computeIfAbsent(container.getItem(),
                    item -> Ingredient.of(container.copyWithCount(1))));
        }
        return ingredients;
    }

    @Override
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, RegistryAccess registries) {
        ItemStack container = ((CookingPotRecipe) recipe).getOutputContainer();
        if (!container.isEmpty()) {
            Ingredient cached = CONTAINER_INGREDIENTS.computeIfAbsent(container.getItem(),
                    item -> Ingredient.of(container.copyWithCount(1)));
            if (IngredientUtil.equals(stack.getIngredient(), cached)) {
                return output;
            }
        }
        return ICookCapability.super.getIngredientCount(recipe, output, stack, registries);
    }

    @Override
    public List<ItemStack> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
        List<ItemStack> inputs = new ArrayList<>();
        if (level.getBlockEntity(pos) instanceof CookingPotBlockEntity pot) {
            ItemStackHandler inventory = pot.getInventory();
            for (int i = 0; i < 6; i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    inputs.add(stack.copy());
                }
            }
            ItemStack container = inventory.getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT);
            if (!container.isEmpty()) {
                inputs.add(container.copy());
            }
        }
        return inputs;
    }

    @Override
    public boolean isValidWorkBlock(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CookingPotBlockEntity pot && pot.isHeated();
    }

    @Override
    public CookResult cookTick(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        if (!(level.getBlockEntity(pos) instanceof CookingPotBlockEntity pot)) {
            return CookResult.INTERRUPTED;
        }

        CookingPotRecipe recipe = (CookingPotRecipe) node.getRecipe(LevelRecipeLookup.of(level));
        if (recipe == null) {
            return CookResult.INTERRUPTED;
        }

        int required = node.calculateCount(new WorldContext(MaidWorldView.of(maid), LevelRecipeLookup.of(level)));
        if (required <= 0) {
            return CookResult.DONE;
        }

        IItemHandler maidInv = maid.getAvailableInv(false);
        ItemStackHandler inventory = pot.getInventory();

        ItemStack output = inventory.getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
        if (!output.isEmpty()) {
            ItemStack moving = output.copy();
            ItemStack rest = ItemHandlerHelper.insertItemStacked(maidInv, moving, false);
            int taken = moving.getCount() - rest.getCount();
            if (taken <= 0) {
                return CookResult.INTERRUPTED;
            }
            inventory.setStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT, rest);
            pot.setChanged();
            maid.swing(InteractionHand.MAIN_HAND);
            if (node.getIngredient().test(output)) {
                required -= taken;
                if (required <= 0) {
                    return CookResult.DONE;
                }
            }
        }

        ItemStack container = recipe.getOutputContainer();
        ItemStack meal = inventory.getStackInSlot(CookingPotBlockEntity.MEAL_DISPLAY_SLOT);
        if (!meal.isEmpty()) {
            if (!node.getIngredient().test(meal)) {
                InvUtil.getItemToMaid(maid,
                        inventory.extractItem(CookingPotBlockEntity.MEAL_DISPLAY_SLOT, meal.getCount(), false));
                pot.setChanged();
                maid.swing(InteractionHand.MAIN_HAND);
                return CookResult.PROGRESS;
            }
            if (!container.isEmpty() && !ensureContainer(maid, maidInv, inventory, container, 1)) {
                return CookResult.INTERRUPTED;
            }
            return CookResult.PROGRESS;
        }

        if (!pot.isHeated()) {
            return CookResult.INTERRUPTED;
        }

        if (!container.isEmpty() && !ensureContainer(maid, maidInv, inventory, container, required)) {
            return CookResult.INTERRUPTED;
        }

        List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .toList();
        if (ingredients.isEmpty() || ingredients.size() > 6) {
            return CookResult.INTERRUPTED;
        }

        boolean[] matched = new boolean[ingredients.size()];
        int nonEmpty = 0;
        boolean valid = true;
        for (int slot = 0; slot < 6; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            nonEmpty++;
            boolean found = false;
            for (int i = 0; i < ingredients.size(); i++) {
                if (!matched[i] && ingredients.get(i).test(stack)) {
                    matched[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                valid = false;
            } else if (stack.getCount() > 1) {
                InvUtil.getItemToMaid(maid, inventory.extractItem(slot, stack.getCount() - 1, false));
            }
        }

        if (valid && nonEmpty == ingredients.size()) {
            pot.setChanged();
            return CookResult.PROGRESS;
        }

        if (!valid) {
            for (int slot = 0; slot < 6; slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    InvUtil.getItemToMaid(maid, inventory.extractItem(slot, stack.getCount(), false));
                }
            }
            matched = new boolean[ingredients.size()];
        }

        int slot = 0;
        for (int i = 0; i < ingredients.size(); i++) {
            if (matched[i]) {
                continue;
            }
            while (slot < 6 && !inventory.getStackInSlot(slot).isEmpty()) {
                slot++;
            }
            if (slot >= 6) {
                return CookResult.INTERRUPTED;
            }
            List<ItemStack> extracted = InvUtil.extractFull(maidInv, 1, ingredients.get(i), false);
            if (extracted.isEmpty()) {
                pot.setChanged();
                return CookResult.INTERRUPTED;
            }
            inventory.setStackInSlot(slot, extracted.getFirst().copyWithCount(1));
            slot++;
        }

        pot.setChanged();
        maid.swing(InteractionHand.MAIN_HAND);
        return CookResult.PROGRESS;
    }

    private static boolean ensureContainer(EntityMaid maid, IItemHandler maidInv, ItemStackHandler inventory,
                                           ItemStack container, int want) {
        ItemStack slotStack = inventory.getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT);
        if (!slotStack.isEmpty() && !ItemStack.isSameItem(slotStack, container)) {
            InvUtil.getItemToMaid(maid,
                    inventory.extractItem(CookingPotBlockEntity.CONTAINER_SLOT, slotStack.getCount(), false));
            slotStack = ItemStack.EMPTY;
        }

        int space = container.getMaxStackSize() - slotStack.getCount();
        if (space > 0) {
            int need = Math.min(want, space);
            List<ItemStack> extracted = InvUtil.extractPartial(maidInv, need,
                    Ingredient.of(container.copyWithCount(1)), false);
            for (ItemStack stack : extracted) {
                ItemStack rest = inventory.insertItem(CookingPotBlockEntity.CONTAINER_SLOT, stack, false);
                if (!rest.isEmpty()) {
                    InvUtil.getItemToMaid(maid, rest);
                }
            }
        }

        return !inventory.getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT).isEmpty();
    }

    @Override
    public int getTickInterval() {
        return 20;
    }
}
