package com.mastermarisa.maid_restaurant.compat.bakeries.capability;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.capability.CapabilityRegistry;
import com.mastermarisa.maid_restaurant.capability.CookResult;
import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.core.world.MaidWorldView;
import com.mastermarisa.maid_restaurant.core.world.WorldContext;
import com.mastermarisa.maid_restaurant.uitls.InvUtil;
import com.renyigesai.bakeries.common.blocks.blander.BlenderBlockEntity;
import com.renyigesai.bakeries.common.init.BakeriesItems;
import com.renyigesai.bakeries.common.recipe.BlenderRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BlenderCapability implements ICookCapability {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("bakeries", "blender");
    private static final Map<Item, Ingredient> CARRIER_MAP = new ConcurrentHashMap<>();

    public static void register() {
        CapabilityRegistry.register(new BlenderCapability());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return BakeriesItems.BLENDER.get().getDefaultInstance(); }

    @Override
    public RecipeType<?> getRecipeType() { return BlenderRecipe.Type.INSTANCE; }

    @Override
    public List<Ingredient> getRequiredIngredients(Recipe<?> recipe) {
        // 1.21.1: BlenderRecipe 不再覆写 Recipe#getIngredients，原料列表现由 getInputItems() 提供
        // （父类默认实现返回空表，不能再用 ICookCapability.super.getRequiredIngredients）。
        List<Ingredient> ingredients = new ArrayList<>(((BlenderRecipe) recipe).getInputItems().stream()
                .filter(i -> !i.isEmpty()).toList());
        ItemStack carrier = ((BlenderRecipe) recipe).getContainer();
        if (!carrier.isEmpty()) {
            ingredients.add(CARRIER_MAP.computeIfAbsent(carrier.getItem(), Ingredient::of));
        }
        return ingredients;
    }

    @Override
    public int getIngredientCount(Recipe<?> recipe, int output, IngredientStack stack, RegistryAccess registries) {
        Ingredient ingredient = stack.getIngredient();
        if (ingredient.getItems().length == 1 && ingredient.getItems()[0].is(Items.WATER_BUCKET)) {
            return 1;
        }
        return ICookCapability.super.getIngredientCount(recipe, output, stack, registries);
    }

    @Override
    public List<ItemStack> getExistedInputs(ServerLevel level, BlockPos pos, RecipeNode node) {
        List<ItemStack> inputs = new ArrayList<>();
        if (level.getBlockEntity(pos) instanceof BlenderBlockEntity be) {
            IItemHandler items = be.getInventory();
            for (int i = 0; i < 10; i++) {
                ItemStack stack = items.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    inputs.add(stack);
                }
            }

            ItemStack result = items.getStackInSlot(10);
            BlenderRecipe recipe = (BlenderRecipe) node.getRecipe(LevelRecipeLookup.of(level));
            if (recipe != null && !result.isEmpty()) {
                for (var ingredient : recipe.getInputItems()) {
                    if (!ingredient.isEmpty()) {
                        inputs.add(ingredient.getItems()[0].copyWithCount(result.getCount()));
                    }
                }
            }
        }
        return inputs;
    }

    @Override
    public boolean isValidWorkBlock(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BlenderBlockEntity;
    }

    @Override
    public CookResult cookTick(ServerLevel level, EntityMaid maid, BlockPos pos, RecipeNode node) {
        if (!(level.getBlockEntity(pos) instanceof BlenderBlockEntity be)) {
            return CookResult.INTERRUPTED;
        }

        BlenderRecipe recipe = (BlenderRecipe) node.getRecipe(LevelRecipeLookup.of(level));
        if (recipe == null) {
            return CookResult.INTERRUPTED;
        }

        int required = node.calculateCount(new WorldContext(MaidWorldView.of(maid), LevelRecipeLookup.of(level)));
        if (required <= 0) {
            return CookResult.DONE;
        }

        IItemHandler maidInv = maid.getAvailableInv(false);
        ItemStackHandler items = be.getInventory();

        ItemStack result = items.extractItem(10, 64, false);
        ItemStack restItem = ItemHandlerHelper.insertItemStacked(maidInv, result, false);
        if (!restItem.isEmpty()) {
            ItemEntity dropItem = maid.spawnAtLocation(restItem);
            if (dropItem != null) {
                dropItem.setPickUpDelay(0);
            }
        }
        be.setChanged();

        if (node.getIngredient().test(result)) {
            required -= result.getCount() - restItem.getCount();
            if (required <= 0) {
                return CookResult.DONE;
            }
        }

        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                inputs.add(stack);
            }
        }

        List<Ingredient> ingredients = getRequiredIngredients(recipe);
        boolean shouldUpdate = RecipeMatcher.findMatches(inputs, ingredients) == null;

        if (!shouldUpdate) {
            return CookResult.PROGRESS;
        }

        for (int i = 0; i < 10; i++) {
            ItemStack stack = be.removeItem(i, 64);
            if (!stack.isEmpty()) {
                InvUtil.getItemToMaid(maid, stack);
                be.setChanged();
            }
        }

        for (var ingredient : ingredients) {
            List<ItemStack> itemStacks = InvUtil.extractFull(maidInv, 1, ingredient, true);
            if (itemStacks.isEmpty()) {
                return CookResult.INTERRUPTED;
            }
        }

        for (int i = 0; i < ingredients.size() - 1; i++) {
            Ingredient ingredient = ingredients.get(i);
            items.setStackInSlot(i, InvUtil.extractFull(maidInv, 1, ingredient, false).get(0));
        }

        Ingredient ingredient = ingredients.get(ingredients.size() - 1);
        ItemStack stack = InvUtil.extractFull(maidInv, 1, ingredient, false).get(0);
        if (recipe.getContainer().isEmpty()) {
            items.setStackInSlot(ingredients.size() - 1, stack);
        } else {
            items.setStackInSlot(9, stack);
        }
        be.setChanged();

        return CookResult.PROGRESS;
    }

    @Override
    public int getTickInterval() {
        return 40;
    }
}
