package com.mastermarisa.maid_restaurant.compat.rs.storage;

import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.storage.StorageRegistry;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.content.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class RSStorage implements IMaidStorage {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("refinedstorage", "terminal");

    public static void register() {
        StorageRegistry.register(new RSStorage());
    }

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public ItemStack getIcon() { return Blocks.INSTANCE.getGrid().getDefault().asItem().getDefaultInstance(); }

    @Override
    public boolean isValid(Level level, BlockPos pos) {
        return getNetwork(level, pos) != null;
    }

    @Override
    public List<ItemStack> extract(Level level, BlockPos pos, Ingredient ingredient, int amount, boolean simulate) {
        List<ItemStack> results = new ArrayList<>();
        StorageNetworkComponent inv = getStorage(level, pos);
        if (inv != null) {
            Action action = simulate ? Action.SIMULATE : Action.EXECUTE;
            for (ItemStack key : ingredient.getItems()) {
                ResourceKey resource = getResourceKey(key);
                if (resource == null) continue;
                long extracted = inv.extract(resource, amount, action, Actor.EMPTY);
                if (extracted <= 0) continue;
                long left = extracted;
                while (left > 0) {
                    int scheduled = (int) Math.min(left, key.getMaxStackSize());
                    results.add(key.copyWithCount(scheduled));
                    left -= scheduled;
                }
                amount -= (int) extracted;
                if (amount <= 0)
                    break;
            }
        }
        return results;
    }

    @Override
    public ItemStack insert(Level level, BlockPos pos, ItemStack stack, boolean simulate) {
        StorageNetworkComponent inv = getStorage(level, pos);
        if (inv != null) {
            ResourceKey resource = getResourceKey(stack);
            if (resource != null) {
                Action action = simulate ? Action.SIMULATE : Action.EXECUTE;
                long inserted = inv.insert(resource, stack.getCount(), action, Actor.EMPTY);
                ItemStack result = stack.copy();
                result.shrink((int) inserted);
                return result;
            }
        }
        return stack;
    }

    @Override
    public int count(Level level, BlockPos pos, Ingredient ingredient) {
        StorageNetworkComponent inv = getStorage(level, pos);
        if (inv != null) {
            long total = 0;
            for (ItemStack key : ingredient.getItems()) {
                ResourceKey resource = getResourceKey(key);
                if (resource == null) continue;
                total += inv.get(resource);
                if (total > Integer.MAX_VALUE) {
                    return Integer.MAX_VALUE;
                }
            }
            return (int) total;
        }
        return 0;
    }

    /**
     * 将原版物品堆转换为 Refined Storage 的资源键
     */
    @Nullable
    private static ResourceKey getResourceKey(ItemStack stack) {
        return RefinedStorageApi.INSTANCE.getItemResourceFactory().create(stack)
                .map(ResourceAmount::resource)
                .orElse(null);
    }

    @Nullable
    private static StorageNetworkComponent getStorage(Level level, BlockPos pos) {
        Network network = getNetwork(level, pos);
        return network == null ? null : network.getComponent(StorageNetworkComponent.class);
    }

    /**
     * 1.21.1 的 Refined Storage 不再提供 {@code API.instance().getNetworkNodeManager(level)}，
     * 网络节点改由方块实体持有的 {@link InWorldNetworkNodeContainer} 暴露。
     */
    @Nullable
    private static Network getNetwork(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof AbstractNetworkNodeContainerBlockEntity<?> be) {
            for (InWorldNetworkNodeContainer container : be.getContainerProvider().getContainers()) {
                NetworkNode node = container.getNode();
                if (node == null) continue;
                Network network = node.getNetwork();
                if (network != null) return network;
            }
        }
        return null;
    }
}
