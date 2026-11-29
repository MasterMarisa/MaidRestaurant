package com.mastermarisa.maid_restaurant.data.restaurant;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class RestaurantRegistry extends SavedData {
    private static final String DATA_NAME = "maid_restaurant_restaurants";
    private static final String TAG_PLAYERS = "players";
    private static final String TAG_PLAYER = "player";
    private static final String TAG_RESTAURANTS = "restaurants";
    private static final String TAG_UUID = "uuid";
    private static final String TAG_NAME = "name";

    public static final int MAX_PER_PLAYER = 16;
    public static final int MAX_NAME_LENGTH = 30;

    public enum Fail {
        NONE, EMPTY, TOO_LONG, DUPLICATE, LIMIT, NOT_OWNER, NOT_FOUND
    }

    public record Entry(UUID uuid, String name) {
        public RestaurantKey asKey() {
            return new RestaurantKey(uuid, name);
        }
    }

    public record Result(@Nullable Entry entry, Fail fail) {
        public static Result ok(Entry entry) {
            return new Result(entry, Fail.NONE);
        }

        public static Result fail(Fail fail) {
            return new Result(null, fail);
        }

        public boolean isSuccess() {
            return this.fail == Fail.NONE;
        }
    }

    private final Map<UUID, LinkedHashMap<UUID, String>> byOwner = new LinkedHashMap<>();
    @Nullable
    private MinecraftServer server;

    public RestaurantRegistry() {
    }

    public static RestaurantRegistry get(MinecraftServer server) {
        RestaurantRegistry registry = server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RestaurantRegistry::new, RestaurantRegistry::load),
                DATA_NAME);
        registry.server = server;
        return registry;
    }

    public static RestaurantRegistry of(ServerPlayer player) {
        return get(player.server);
    }

    public static String failKey(Fail fail) {
        return switch (fail) {
            case EMPTY -> "message.maid_restaurant.restaurant.empty";
            case TOO_LONG -> "message.maid_restaurant.restaurant.too_long";
            case DUPLICATE -> "message.maid_restaurant.restaurant.duplicate";
            case LIMIT -> "message.maid_restaurant.restaurant.limit";
            case NOT_OWNER -> "message.maid_restaurant.restaurant.not_owner";
            case NOT_FOUND -> "message.maid_restaurant.restaurant.not_found";
            case NONE -> "";
        };
    }

    public static Component failMessage(Fail fail) {
        String key = failKey(fail);
        MutableComponent message = key.isEmpty() ? Component.empty() : Component.translatable(key);
        return message.withStyle(ChatFormatting.RED);
    }

    public List<Entry> list(UUID owner) {
        Map<UUID, String> restaurants = this.byOwner.get(owner);
        if (restaurants == null || restaurants.isEmpty()) {
            return List.of();
        }
        List<Entry> entries = new ArrayList<>(restaurants.size());
        restaurants.forEach((uuid, name) -> entries.add(new Entry(uuid, name)));
        return entries;
    }

    @Nullable
    public Entry find(UUID uuid) {
        for (Map<UUID, String> restaurants : this.byOwner.values()) {
            String name = restaurants.get(uuid);
            if (name != null) {
                return new Entry(uuid, name);
            }
        }
        return null;
    }

    @Nullable
    public UUID ownerOf(UUID uuid) {
        for (Map.Entry<UUID, LinkedHashMap<UUID, String>> owner : this.byOwner.entrySet()) {
            if (owner.getValue().containsKey(uuid)) {
                return owner.getKey();
            }
        }
        return null;
    }

    public boolean isOwner(UUID uuid, UUID player) {
        Map<UUID, String> restaurants = this.byOwner.get(player);
        return restaurants != null && restaurants.containsKey(uuid);
    }

    @Nullable
    public Entry findByName(UUID owner, String name) {
        Map<UUID, String> restaurants = this.byOwner.get(owner);
        if (restaurants == null) {
            return null;
        }
        for (Map.Entry<UUID, String> entry : restaurants.entrySet()) {
            if (entry.getValue().equals(name)) {
                return new Entry(entry.getKey(), entry.getValue());
            }
        }
        return null;
    }

    public Result create(UUID owner, String name) {
        String trimmed = trim(name);
        Fail fail = validate(trimmed);
        if (fail != Fail.NONE) {
            return Result.fail(fail);
        }
        LinkedHashMap<UUID, String> restaurants = this.byOwner.computeIfAbsent(owner, key -> new LinkedHashMap<>());
        if (restaurants.size() >= MAX_PER_PLAYER) {
            return Result.fail(Fail.LIMIT);
        }
        if (containsName(restaurants, trimmed)) {
            return Result.fail(Fail.DUPLICATE);
        }
        UUID uuid = UUID.randomUUID();
        restaurants.put(uuid, trimmed);
        this.setDirty();
        return Result.ok(new Entry(uuid, trimmed));
    }

    public Result rename(UUID owner, UUID uuid, String name) {
        String trimmed = trim(name);
        Fail fail = validate(trimmed);
        if (fail != Fail.NONE) {
            return Result.fail(fail);
        }
        LinkedHashMap<UUID, String> restaurants = this.byOwner.get(owner);
        if (restaurants == null || !restaurants.containsKey(uuid)) {
            return Result.fail(Fail.NOT_FOUND);
        }
        if (containsName(restaurants, trimmed) && !trimmed.equals(restaurants.get(uuid))) {
            return Result.fail(Fail.DUPLICATE);
        }
        restaurants.put(uuid, trimmed);
        this.setDirty();
        return Result.ok(new Entry(uuid, trimmed));
    }

    public Fail delete(UUID owner, UUID uuid) {
        LinkedHashMap<UUID, String> restaurants = this.byOwner.get(owner);
        if (restaurants == null || restaurants.remove(uuid) == null) {
            return Fail.NOT_FOUND;
        }
        this.setDirty();
        return Fail.NONE;
    }

    public Result findOrCreate(UUID owner, String name) {
        String trimmed = trim(name);
        Entry existing = findByName(owner, trimmed);
        if (existing != null) {
            return Result.ok(existing);
        }
        return create(owner, trimmed);
    }

    public void syncDisplay(ItemStack itemStack) {
        RestaurantKey key = RestaurantKey.get(itemStack);
        if (key.isEmpty()) {
            return;
        }
        Entry entry = find(key.uuid());
        if (entry == null) {
            return;
        }
        UUID owner = ownerOf(key.uuid());
        UUID cachedOwner = RestaurantKey.getOwner(itemStack);
        String ownerName = RestaurantKey.getOwnerName(itemStack);
        boolean changed = !entry.name().equals(key.name()) || !Objects.equals(owner, cachedOwner);
        if (owner != null && this.server != null) {
            ServerPlayer online = this.server.getPlayerList().getPlayer(owner);
            if (online != null) {
                String name = online.getGameProfile().getName();
                changed |= !name.equals(ownerName);
                ownerName = name;
            }
        }
        if (changed) {
            RestaurantKey.set(itemStack, entry.asKey(), owner, ownerName);
        }
    }

    private static String trim(@Nullable String name) {
        return name == null ? "" : name.trim();
    }

    private static Fail validate(String name) {
        if (name.isEmpty()) {
            return Fail.EMPTY;
        }
        if (name.length() > MAX_NAME_LENGTH) {
            return Fail.TOO_LONG;
        }
        return Fail.NONE;
    }

    private static boolean containsName(Map<UUID, String> restaurants, String name) {
        for (String existing : restaurants.values()) {
            if (existing.equals(name)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag players = new ListTag();
        this.byOwner.forEach((owner, restaurants) -> {
            if (restaurants.isEmpty()) {
                return;
            }
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID(TAG_PLAYER, owner);
            ListTag list = new ListTag();
            restaurants.forEach((uuid, name) -> {
                CompoundTag entryTag = new CompoundTag();
                entryTag.putUUID(TAG_UUID, uuid);
                entryTag.putString(TAG_NAME, name);
                list.add(entryTag);
            });
            playerTag.put(TAG_RESTAURANTS, list);
            players.add(playerTag);
        });
        tag.put(TAG_PLAYERS, players);
        return tag;
    }

    public static RestaurantRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        RestaurantRegistry registry = new RestaurantRegistry();
        ListTag players = tag.getList(TAG_PLAYERS, Tag.TAG_COMPOUND);
        for (int i = 0; i < players.size(); i++) {
            CompoundTag playerTag = players.getCompound(i);
            if (!playerTag.hasUUID(TAG_PLAYER)) {
                continue;
            }
            LinkedHashMap<UUID, String> restaurants = new LinkedHashMap<>();
            ListTag list = playerTag.getList(TAG_RESTAURANTS, Tag.TAG_COMPOUND);
            for (int j = 0; j < list.size(); j++) {
                CompoundTag entryTag = list.getCompound(j);
                if (!entryTag.hasUUID(TAG_UUID)) {
                    continue;
                }
                restaurants.put(entryTag.getUUID(TAG_UUID), entryTag.getString(TAG_NAME));
            }
            registry.byOwner.put(playerTag.getUUID(TAG_PLAYER), restaurants);
        }
        return registry;
    }
}
