package com.mastermarisa.maid_restaurant.core.recipe;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.utils.IngredientUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class RecipeCacheBuilder {
    private static final String TAG_POOL_ENTRY = "ingredient";
    private static final int MAX_LOGGED_SKIPS = 5;
    private static final int MAX_WARNED_RESULTS = 32;
    private static final Set<ResourceLocation> WARNED_RESULTS = ConcurrentHashMap.newKeySet();

    // 配方ID -> 堆叠处理过的 Ingredient 列表
    private static final ConcurrentHashMap<ResourceLocation, List<IngredientStack>> INGREDIENT_STACK_MAP;
    // Ingredient -> 输出匹配 Ingredient 的配方ID
    public static final ConcurrentHashMap<Ingredient, List<ResourceLocation>> MATCHED_RECIPE_MAP;

    public static void buildCache(RecipeManager recipeManager, HolderLookup.Provider registries) {
        long start = System.nanoTime();

        Map<ResourceLocation, List<IngredientStack>> ingredientMap = new LinkedHashMap<>();
        Map<String, IngredientGroup> ingredientGroups = new LinkedHashMap<>();
        Map<Ingredient, String> keyCache = new IdentityHashMap<>();
        Map<ResourceLocation, Recipe<?>> recipes = new LinkedHashMap<>();
        Map<Class<?>, ResourceLocation> warnedIngredients = new HashMap<>();
        int[] skippedRecipes = new int[1];
        int[] skippedGroups = new int[1];

        for (var capability : CookCapabilityRegistry.getAll()) {
            List<RecipeHolder<?>> capabilityRecipes;
            try {
                capabilityRecipes = getAllRecipesFor(recipeManager, capability.getRecipeType());
            } catch (Throwable throwable) {
                CompatGuard.rethrowIfFatal(throwable);
                MaidRestaurant.LOGGER.error("Recipe cache: cannot list recipes of {} ({}); its recipes are skipped.",
                        capability.getID(), throwable, throwable);
                continue;
            }

            for (RecipeHolder<?> holder : capabilityRecipes) {
                if (!CookCapabilityRegistry.isActive(capability)) {
                    break;
                }
                ResourceLocation id = holder.id();
                if (ingredientMap.containsKey(id)) {
                    continue;
                }

                try {
                    collectRecipe(capability, holder.value(), id, ingredientMap, ingredientGroups,
                            keyCache, recipes, warnedIngredients);
                } catch (Throwable throwable) {
                    CompatGuard.rethrowIfFatal(throwable);
                    reportSkipped(skippedRecipes, "recipe " + id, throwable);
                }
            }
        }

        // 先按产物物品建索引，避免每个材料都扫描全部配方
        Map<Item, List<RecipeEntry>> resultIndex = new HashMap<>();
        int order = 0;
        for (var entry : new ArrayList<>(recipes.entrySet())) {
            ResourceLocation id = entry.getKey();
            Recipe<?> recipe = entry.getValue();
            try {
                ItemStack result = recipe.getResultItem(registries);
                RecipeEntry indexed = new RecipeEntry(id, recipe, result, order++);
                if (!result.isEmpty()) {
                    resultIndex.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(indexed);
                }
            } catch (Throwable throwable) {
                CompatGuard.rethrowIfFatal(throwable);
                recipes.remove(id);
                ingredientMap.remove(id);
                reportSkipped(skippedRecipes, "recipe " + id, throwable);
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
                                      ResourceLocation id,
                                      Map<ResourceLocation, List<IngredientStack>> ingredientMap,
                                      Map<String, IngredientGroup> ingredientGroups,
                                      Map<Ingredient, String> keyCache,
                                      Map<ResourceLocation, Recipe<?>> recipes,
                                      Map<Class<?>, ResourceLocation> warnedIngredients) {
        boolean valid = true;
        List<IngredientStack> stacks = new ArrayList<>();
        for (Ingredient ingredient : capability.getRequiredIngredients(recipe)) {
            if (ingredient.getItems().length == 0) {
                valid = false;
                break;
            }

            String key;
            try {
                key = keyOf(ingredient, keyCache);
            } catch (RuntimeException | LinkageError exception) {
                if (warnedIngredients.putIfAbsent(ingredient.getClass(), id) == null) {
                    MaidRestaurant.LOGGER.warn("Skipping recipe {}: ingredient {} cannot be serialized: {}",
                            id, ingredient.getClass().getName(), exception.toString());
                }
                valid = false;
                break;
            }

            // 保留配方原本的 Ingredient 实例：部分 capability 会用对象身份筛选配方材料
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
            recipes.putIfAbsent(id, recipe);
            ingredientMap.put(id, stacks);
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
                ids.add(entry.id());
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
     * 材料按序列化内容去重后建池，配方和匹配表只保存池下标。
     */
    public static byte[] createSnapshot() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        Map<String, Integer> poolIndex = new LinkedHashMap<>();
        List<ListTag> poolData = new ArrayList<>();
        Map<Ingredient, String> keyCache = new IdentityHashMap<>();

        for (List<IngredientStack> stacks : INGREDIENT_STACK_MAP.values()) {
            for (IngredientStack stack : stacks) {
                addToPool(stack.getIngredient(), poolIndex, poolData, keyCache);
            }
        }
        for (Ingredient ingredient : MATCHED_RECIPE_MAP.keySet()) {
            addToPool(ingredient, poolIndex, poolData, keyCache);
        }

        buffer.writeVarInt(poolData.size());
        for (ListTag data : poolData) {
            // FriendlyByteBuf 只提供 CompoundTag 的读写，这里包一层
            CompoundTag wrapper = new CompoundTag();
            wrapper.put(TAG_POOL_ENTRY, data);
            buffer.writeNbt(wrapper);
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
            CompoundTag wrapper = buffer.readNbt();
            ListTag ingredientTag = wrapper == null ? new ListTag() : wrapper.getList(TAG_POOL_ENTRY, Tag.TAG_COMPOUND);
            pool.add(IngredientUtil.fromTag(ingredientTag));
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

        MaidRestaurant.LOGGER.info("Applied Recipe Cache Snapshot With %d Entries.".formatted(matchedMap.size()));
    }

    private static void addToPool(Ingredient ingredient, Map<String, Integer> poolIndex,
                                  List<ListTag> poolData, Map<Ingredient, String> keyCache) {
        String key = keyOf(ingredient, keyCache);
        if (!poolIndex.containsKey(key)) {
            poolIndex.put(key, poolData.size());
            poolData.add(IngredientUtil.toTag(ingredient));
        }
    }

    /**
     * 为 Ingredient 生成用于去重匹配的稳定键，但不会替换原始 Ingredient 实例。
     * <p>
     * 1.20.1 用 {@code Ingredient#toNetwork} 的字节做键；1.21.1 那套网络 API 需要 {@code RegistryFriendlyByteBuf}，
     * 因此这里改用 {@link IngredientUtil#toTag} 的 NBT 文本作为稳定键。
     */
    private static String keyOf(Ingredient ingredient, Map<Ingredient, String> cache) {
        String key = cache.get(ingredient);
        if (key != null) {
            return key;
        }
        key = IngredientUtil.toTag(ingredient).toString();
        cache.put(ingredient, key);
        return key;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static List<RecipeHolder<?>> getAllRecipesFor(RecipeManager recipeManager, RecipeType<?> recipeType) {
        try {
            return (List<RecipeHolder<?>>) (List) recipeManager.getAllRecipesFor((RecipeType) recipeType);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.error("Cannot list recipes of type {}: {}", recipeType, throwable.toString());
            return List.of();
        }
    }

    public static ItemStack resultOf(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        try {
            return holder.value().getResultItem(registries);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            ResourceLocation id = holder.id();
            if (WARNED_RESULTS.size() < MAX_WARNED_RESULTS && WARNED_RESULTS.add(id)) {
                MaidRestaurant.LOGGER.warn("Recipe {} cannot produce a result item; it is hidden from the cooking guide: {}",
                        id, throwable.toString());
            }
            return ItemStack.EMPTY;
        }
    }

    public static List<RecipeHolder<?>> getDisplayableRecipes(RecipeManager recipeManager, RecipeType<?> recipeType,
                                                              HolderLookup.Provider registries) {
        List<RecipeHolder<?>> all = getAllRecipesFor(recipeManager, recipeType);
        List<RecipeHolder<?>> displayable = new ArrayList<>(all.size());
        for (RecipeHolder<?> holder : all) {
            if (!resultOf(holder, registries).isEmpty()) {
                displayable.add(holder);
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

    private record RecipeEntry(ResourceLocation id, Recipe<?> recipe, ItemStack result, int order) {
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
