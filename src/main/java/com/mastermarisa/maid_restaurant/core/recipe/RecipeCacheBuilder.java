package com.mastermarisa.maid_restaurant.core.recipe;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.utils.IngredientUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RecipeCacheBuilder {
    private static final int MAX_LOGGED_SKIPS = 5;
    private static final int MAX_WARNED_RESULTS = 32;
    private static final Set<ResourceLocation> WARNED_RESULTS = ConcurrentHashMap.newKeySet();

    // 配方ID -> 堆叠处理过的 Ingredient 列表
    private static final ConcurrentHashMap<ResourceLocation, List<IngredientStack>> INGREDIENT_STACK_MAP;
    // Ingredient -> 输出匹配 Ingredient 的配方ID
    public static final ConcurrentHashMap<Ingredient, List<ResourceLocation>> MATCHED_RECIPE_MAP;

    public static void buildCache(RecipeManager recipeManager, RegistryAccess registryAccess) {
        long start = System.nanoTime();

        Map<ResourceLocation, List<IngredientStack>> ingredientMap = new LinkedHashMap<>();
        Map<IngredientKey, IngredientGroup> ingredientGroups = new LinkedHashMap<>();
        Map<Ingredient, IngredientKey> keyCache = new IdentityHashMap<>();
        Map<ResourceLocation, Recipe<?>> recipes = new LinkedHashMap<>();
        Map<Class<?>, ResourceLocation> warnedIngredients = new HashMap<>();
        int[] skippedRecipes = new int[1];
        int[] skippedGroups = new int[1];

        for (var capability : CookCapabilityRegistry.getAll()) {
            List<Recipe<?>> capabilityRecipes;
            try {
                capabilityRecipes = getAllRecipesFor(recipeManager, capability.getRecipeType());
            } catch (Throwable throwable) {
                CompatGuard.rethrowIfFatal(throwable);
                MaidRestaurant.LOGGER.error("Recipe cache: cannot list recipes of {} ({}); its recipes are skipped.",
                        capability.getID(), throwable, throwable);
                continue;
            }

            for (Recipe<?> recipe : capabilityRecipes) {
                if (!CookCapabilityRegistry.isActive(capability)) {
                    break;
                }
                if (ingredientMap.containsKey(recipe.getId())) {
                    continue;
                }

                try {
                    collectRecipe(capability, recipe, ingredientMap, ingredientGroups, keyCache, recipes, warnedIngredients);
                } catch (Throwable throwable) {
                    CompatGuard.rethrowIfFatal(throwable);
                    reportSkipped(skippedRecipes, "recipe " + recipe.getId(), throwable);
                }
            }
        }

        // 先按产物物品建索引，避免每个材料都扫描全部配方
        Map<Item, List<RecipeEntry>> resultIndex = new HashMap<>();
        int order = 0;
        for (Recipe<?> recipe : new ArrayList<>(recipes.values())) {
            try {
                ItemStack result = recipe.getResultItem(registryAccess);
                RecipeEntry entry = new RecipeEntry(recipe, result, order++);
                if (!result.isEmpty()) {
                    resultIndex.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(entry);
                }
            } catch (Throwable throwable) {
                CompatGuard.rethrowIfFatal(throwable);
                recipes.remove(recipe.getId());
                ingredientMap.remove(recipe.getId());
                reportSkipped(skippedRecipes, "recipe " + recipe.getId(), throwable);
            }
        }

        Map<Ingredient, List<ResourceLocation>> matchedMap = new LinkedHashMap<>();
        for (IngredientGroup group : ingredientGroups.values()) {
            try {
                collectMatches(group, resultIndex, matchedMap);
            } catch (Throwable throwable) {
                CompatGuard.rethrowIfFatal(throwable);
                reportSkipped(skippedGroups, "material " + group.representative.getClass().getName(), throwable);
            }
        }

        INGREDIENT_STACK_MAP.clear();
        INGREDIENT_STACK_MAP.putAll(ingredientMap);
        MATCHED_RECIPE_MAP.clear();
        MATCHED_RECIPE_MAP.putAll(matchedMap);

        long elapsed = (System.nanoTime() - start) / 1_000_000L;
        MaidRestaurant.LOGGER.info("Successfully Loaded Recipe Cache With %d Entries in %d ms."
                .formatted(matchedMap.size(), elapsed));
        if (skippedRecipes[0] > 0 || skippedGroups[0] > 0) {
            MaidRestaurant.LOGGER.warn("Recipe cache: skipped {} recipe(s) and {} material entr{} due to compatibility errors.",
                    skippedRecipes[0], skippedGroups[0], skippedGroups[0] == 1 ? "y" : "ies");
        }
    }

    private static void collectRecipe(ICookCapability capability,
                                      Recipe<?> recipe,
                                      Map<ResourceLocation, List<IngredientStack>> ingredientMap,
                                      Map<IngredientKey, IngredientGroup> ingredientGroups,
                                      Map<Ingredient, IngredientKey> keyCache,
                                      Map<ResourceLocation, Recipe<?>> recipes,
                                      Map<Class<?>, ResourceLocation> warnedIngredients) {
        boolean valid = true;
        List<IngredientStack> stacks = new ArrayList<>();
        for (Ingredient ingredient : capability.getRequiredIngredients(recipe)) {
            if (ingredient.getItems().length == 0) {
                valid = false;
                break;
            }

            IngredientKey key;
            try {
                key = keyOf(ingredient, keyCache);
            } catch (RuntimeException | LinkageError exception) {
                if (warnedIngredients.putIfAbsent(ingredient.getClass(), recipe.getId()) == null) {
                    MaidRestaurant.LOGGER.warn("Skipping recipe {}: ingredient {} cannot be serialized: {}",
                            recipe.getId(), ingredient.getClass().getName(), exception.toString());
                }
                valid = false;
                break;
            }

            ingredientGroups.computeIfAbsent(key, k -> new IngredientGroup(ingredient))
                    .add(ingredient);

            boolean matched = false;
            for (IngredientStack stack : stacks) {
                if (stack.is(ingredient)) {
                    stack.setCount(stack.getCount() + 1);
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                stacks.add(new IngredientStack(ingredient));
            }
        }
        if (valid) {
            recipes.putIfAbsent(recipe.getId(), recipe);
            ingredientMap.put(recipe.getId(), stacks);
        }
    }

    private static void collectMatches(IngredientGroup group,
                                       Map<Item, List<RecipeEntry>> resultIndex,
                                       Map<Ingredient, List<ResourceLocation>> matchedMap) {
        Ingredient ingredient = group.representative;
        List<RecipeEntry> candidates = new ArrayList<>();
        Set<Recipe<?>> seen = new HashSet<>();
        for (ItemStack stack : ingredient.getItems()) {
            List<RecipeEntry> entries = resultIndex.get(stack.getItem());
            if (entries == null) {
                continue;
            }
            for (RecipeEntry entry : entries) {
                if (seen.add(entry.recipe())) {
                    candidates.add(entry);
                }
            }
        }

        if (candidates.isEmpty()) {
            return;
        }

        candidates.sort(Comparator.comparingInt(RecipeEntry::order));
        List<ResourceLocation> ids = new ArrayList<>();
        for (RecipeEntry entry : candidates) {
            if (ingredient.test(entry.result())) {
                ids.add(entry.recipe().getId());
            }
        }
        if (!ids.isEmpty()) {
            for (Ingredient instance : group.instances) {
                matchedMap.put(instance, ids);
            }
        }
    }

    private static void reportSkipped(int[] counter, String what, Throwable throwable) {
        counter[0]++;
        if (counter[0] == 1) {
            MaidRestaurant.LOGGER.warn("Recipe cache: skipping {}: {}. Further errors of this kind are only counted.",
                    what, throwable.toString(), throwable);
        } else if (counter[0] <= MAX_LOGGED_SKIPS) {
            MaidRestaurant.LOGGER.warn("Recipe cache: skipping {}: {}", what, throwable.toString());
        }
    }

    public static void clearCache() {
        INGREDIENT_STACK_MAP.clear();
        MATCHED_RECIPE_MAP.clear();
    }

    public static boolean isEmpty() {
        return INGREDIENT_STACK_MAP.isEmpty() && MATCHED_RECIPE_MAP.isEmpty();
    }

    /**
     * 把当前缓存压缩成可同步给客户端的紧凑快照。
     * 材料按网络序列化去重后建池，配方和匹配表只保存池下标。
     */
    public static byte[] createSnapshot() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        Map<IngredientKey, Integer> poolIndex = new LinkedHashMap<>();
        List<byte[]> poolData = new ArrayList<>();
        Map<Ingredient, IngredientKey> keyCache = new IdentityHashMap<>();

        for (List<IngredientStack> stacks : INGREDIENT_STACK_MAP.values()) {
            for (IngredientStack stack : stacks) {
                addToPool(stack.getIngredient(), poolIndex, poolData, keyCache);
            }
        }
        for (Ingredient ingredient : MATCHED_RECIPE_MAP.keySet()) {
            addToPool(ingredient, poolIndex, poolData, keyCache);
        }

        buffer.writeVarInt(poolData.size());
        for (byte[] data : poolData) {
            buffer.writeByteArray(data);
        }

        buffer.writeVarInt(INGREDIENT_STACK_MAP.size());
        for (var entry : INGREDIENT_STACK_MAP.entrySet()) {
            buffer.writeResourceLocation(entry.getKey());
            List<IngredientStack> stacks = entry.getValue();
            buffer.writeVarInt(stacks.size());
            for (IngredientStack stack : stacks) {
                buffer.writeVarInt(poolIndex.get(keyOf(stack.getIngredient(), keyCache)));
                buffer.writeVarInt(stack.getCount());
            }
        }

        Map<Integer, LinkedHashSet<ResourceLocation>> matchedByIndex = new LinkedHashMap<>();
        for (var entry : MATCHED_RECIPE_MAP.entrySet()) {
            int index = poolIndex.get(keyOf(entry.getKey(), keyCache));
            matchedByIndex.computeIfAbsent(index, key -> new LinkedHashSet<>()).addAll(entry.getValue());
        }

        buffer.writeVarInt(matchedByIndex.size());
        for (var entry : matchedByIndex.entrySet()) {
            buffer.writeVarInt(entry.getKey());
            buffer.writeVarInt(entry.getValue().size());
            for (ResourceLocation recipeId : entry.getValue()) {
                buffer.writeResourceLocation(recipeId);
            }
        }

        byte[] data = new byte[buffer.readableBytes()];
        buffer.readBytes(data);
        return data;
    }

    public static void applySnapshot(byte[] data) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));

        int poolSize = buffer.readVarInt();
        List<Ingredient> pool = new ArrayList<>(poolSize);
        for (int i = 0; i < poolSize; i++) {
            byte[] ingredientData = buffer.readByteArray();
            pool.add(Ingredient.fromNetwork(new FriendlyByteBuf(Unpooled.wrappedBuffer(ingredientData))));
        }

        Map<ResourceLocation, List<IngredientStack>> ingredientMap = new LinkedHashMap<>();
        int recipeCount = buffer.readVarInt();
        for (int i = 0; i < recipeCount; i++) {
            ResourceLocation recipeId = buffer.readResourceLocation();
            int stackCount = buffer.readVarInt();
            List<IngredientStack> stacks = new ArrayList<>(stackCount);
            for (int j = 0; j < stackCount; j++) {
                Ingredient ingredient = pool.get(buffer.readVarInt());
                int count = buffer.readVarInt();
                stacks.add(new IngredientStack(ingredient, count));
            }
            ingredientMap.put(recipeId, stacks);
        }

        Map<Ingredient, List<ResourceLocation>> matchedMap = new LinkedHashMap<>();
        int matchedCount = buffer.readVarInt();
        for (int i = 0; i < matchedCount; i++) {
            Ingredient ingredient = pool.get(buffer.readVarInt());
            int idCount = buffer.readVarInt();
            List<ResourceLocation> ids = new ArrayList<>(idCount);
            for (int j = 0; j < idCount; j++) {
                ids.add(buffer.readResourceLocation());
            }
            matchedMap.put(ingredient, ids);
        }

        INGREDIENT_STACK_MAP.clear();
        INGREDIENT_STACK_MAP.putAll(ingredientMap);
        MATCHED_RECIPE_MAP.clear();
        MATCHED_RECIPE_MAP.putAll(matchedMap);
    }

    private static void addToPool(Ingredient ingredient, Map<IngredientKey, Integer> poolIndex,
                                  List<byte[]> poolData, Map<Ingredient, IngredientKey> keyCache) {
        IngredientKey key = keyOf(ingredient, keyCache);
        if (!poolIndex.containsKey(key)) {
            poolIndex.put(key, poolData.size());
            poolData.add(key.data());
        }
    }

    /**
     * 为 Ingredient 生成用于去重匹配的稳定键，但不会替换原始 Ingredient 实例。
     */
    private static IngredientKey keyOf(Ingredient ingredient, Map<Ingredient, IngredientKey> cache) {
        IngredientKey key = cache.get(ingredient);
        if (key != null) {
            return key;
        }

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        ingredient.toNetwork(buffer);
        byte[] data = new byte[buffer.readableBytes()];
        buffer.readBytes(data);
        key = new IngredientKey(data);
        cache.put(ingredient, key);
        return key;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static List<Recipe<?>> getAllRecipesFor(RecipeManager recipeManager, RecipeType<?> recipeType) {
        try {
            return (List<Recipe<?>>) recipeManager.getAllRecipesFor((RecipeType) recipeType);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.error("Cannot list recipes of type {}: {}", recipeType, throwable.toString());
            return List.of();
        }
    }

    public static ItemStack resultOf(Recipe<?> recipe, RegistryAccess registries) {
        try {
            return recipe.getResultItem(registries);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            ResourceLocation id = recipe.getId();
            if (WARNED_RESULTS.size() < MAX_WARNED_RESULTS && WARNED_RESULTS.add(id)) {
                MaidRestaurant.LOGGER.warn("Recipe {} cannot produce a result item; it is hidden from the cooking guide: {}",
                        id, throwable.toString());
            }
            return ItemStack.EMPTY;
        }
    }

    public static List<Recipe<?>> getDisplayableRecipes(RecipeManager recipeManager, RecipeType<?> recipeType,
                                                        RegistryAccess registries) {
        List<Recipe<?>> all = getAllRecipesFor(recipeManager, recipeType);
        List<Recipe<?>> displayable = new ArrayList<>(all.size());
        for (Recipe<?> recipe : all) {
            if (!resultOf(recipe, registries).isEmpty()) {
                displayable.add(recipe);
            }
        }
        return displayable;
    }

    public static List<IngredientStack> getIngredientStacks(ResourceLocation resourceLocation) {
        return INGREDIENT_STACK_MAP.getOrDefault(resourceLocation, List.of());
    }

    @Nullable
    public static IngredientStack findStack(ResourceLocation recipeId, Ingredient ingredient) {
        for (var stack : getIngredientStacks(recipeId)) {
            if (IngredientUtil.equals(stack.getIngredient(), ingredient)) {
                return stack;
            }
        }
        return null;
    }

    static {
        INGREDIENT_STACK_MAP = new ConcurrentHashMap<>();
        MATCHED_RECIPE_MAP = new ConcurrentHashMap<>();
    }

    private record IngredientKey(byte[] data) {
        @Override
        public boolean equals(Object obj) {
            return obj instanceof IngredientKey other && Arrays.equals(this.data, other.data);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(this.data);
        }
    }

    private record RecipeEntry(Recipe<?> recipe, ItemStack result, int order) {
    }

    private static final class IngredientGroup {
        private final Ingredient representative;
        private final List<Ingredient> instances = new ArrayList<>();

        private IngredientGroup(Ingredient representative) {
            this.representative = representative;
            this.instances.add(representative);
        }

        private void add(Ingredient ingredient) {
            if (!this.instances.contains(ingredient)) {
                this.instances.add(ingredient);
            }
        }
    }
}
