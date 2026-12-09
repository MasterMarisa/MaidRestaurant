package com.mastermarisa.maid_restaurant.compat.create.storage;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.foundation.item.SmartInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StockTickerStorage implements IMaidStorage {
    public static final ResourceLocation ID = new ResourceLocation("create", "stock_ticker");
    private static final int SEARCH_RADIUS = 32;
    private static final int SEARCH_HEIGHT = 16;
    private static final int MAX_WAIT = 20 * 600;
    private static final int REQUEST_RETRY = 20;
    private static final Set<BlockPos> WARNED = new HashSet<>();

    public static void register() {
        MaidStorageRegistry.register(new StockTickerStorage());
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public int getPriority() {
        return 1;
    }

    @Override
    public boolean isValid(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof StockTickerBlockEntity ticker && ticker.isKeeperPresent();
    }

    @Override
    public List<ItemStack> extract(Level level, BlockPos pos, Ingredient ingredient, int amount, boolean simulate) {
        if (!simulate) return List.of();
        if (!(level.getBlockEntity(pos) instanceof StockTickerBlockEntity ticker)) return List.of();

        List<ItemStack> results = new ArrayList<>();
        int remaining = amount;
        for (BigItemStack stack : ticker.getRecentSummary().getStacks()) {
            if (remaining <= 0) break;
            if (!ingredient.test(stack.stack)) continue;

            int take = Math.min(stack.count, remaining);
            if (take <= 0) continue;

            results.add(stack.stack.copyWithCount(take));
            remaining -= take;
        }
        return results;
    }

    @Override
    public ItemStack insert(Level level, BlockPos pos, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public int count(Level level, BlockPos pos, Ingredient ingredient) {
        if (!(level.getBlockEntity(pos) instanceof StockTickerBlockEntity ticker)) return 0;
        return ticker.getRecentSummary().getTotalOfMatching(ingredient);
    }

    @Override
    public Extraction beginExtract(Level level, BlockPos pos, Ingredient ingredient, int amount) {
        if (!(level.getBlockEntity(pos) instanceof StockTickerBlockEntity ticker)) {
            return Extraction.failed();
        }
        if (!ticker.isKeeperPresent()) {
            return Extraction.failed();
        }

        BlockPos portPos = findPort(level, pos);
        if (portPos == null) {
            if (WARNED.add(pos.immutable())) {
                MaidRestaurant.LOGGER.warn("No Create package port found near stock ticker at {}", pos);
            }
            return Extraction.failed();
        }
        if (!(level.getBlockEntity(portPos) instanceof PackagePortBlockEntity port)) {
            return Extraction.failed();
        }

        String address = port.addressFilter;
        if (address == null || address.isBlank()) {
            if (WARNED.add(pos.immutable())) {
                MaidRestaurant.LOGGER.warn("Create package port at {} has no address", portPos);
            }
            return Extraction.failed();
        }

        List<ItemStack> initial = collect(level, portPos, ingredient, amount);
        int remaining = amount - count(initial);
        if (remaining <= 0) {
            return Extraction.completed(initial);
        }
        MaidRestaurant.LOGGER.info("Create stock extraction for {} x {}: ticker={}, port={}, address={}",
                ingredient, amount, pos, portPos, address);
        return new StockTickerExtraction(pos, portPos, address.trim(), ingredient, remaining, initial);
    }

    @Nullable
    private static BlockPos findPort(Level level, BlockPos tickerPos) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        boolean bestHasTarget = true;

        ChunkPos center = new ChunkPos(tickerPos);
        int chunkRadius = (SEARCH_RADIUS + 15) >>> 4;
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) continue;

                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof PackagePortBlockEntity port)) continue;
                    if (!port.acceptsPackages) continue;
                    if (port.addressFilter == null || port.addressFilter.isBlank()) continue;

                    BlockPos pos = blockEntity.getBlockPos();
                    if (Math.abs(pos.getY() - tickerPos.getY()) > SEARCH_HEIGHT) continue;

                    boolean hasTarget = port.target != null;
                    double distance = pos.distSqr(tickerPos);
                    if (best == null
                            || (bestHasTarget && !hasTarget)
                            || (bestHasTarget == hasTarget && distance < bestDistance)) {
                        bestDistance = distance;
                        bestHasTarget = hasTarget;
                        best = pos.immutable();
                    }
                }
            }
        }
        return best;
    }

    @Nullable
    private static BlockPos findPortWithPackage(Level level, BlockPos tickerPos, Ingredient ingredient) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        ChunkPos center = new ChunkPos(tickerPos);
        int chunkRadius = (SEARCH_RADIUS + 15) >>> 4;
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) continue;

                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof PackagePortBlockEntity port)) continue;
                    if (!port.acceptsPackages) continue;

                    BlockPos pos = blockEntity.getBlockPos();
                    if (Math.abs(pos.getY() - tickerPos.getY()) > SEARCH_HEIGHT) continue;
                    if (!hasPackage(port, ingredient)) continue;

                    double distance = pos.distSqr(tickerPos);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.immutable();
                    }
                }
            }
        }
        return best;
    }

    private static boolean hasPackage(PackagePortBlockEntity port, Ingredient ingredient) {
        for (int slot = 0; slot < port.inventory.getSlots(); slot++) {
            ItemStack packageStack = port.inventory.getStackInSlot(slot);
            if (!PackageItem.isPackage(packageStack)) continue;

            ItemStackHandler contents = PackageItem.getContents(packageStack);
            for (int i = 0; i < contents.getSlots(); i++) {
                if (ingredient.test(contents.getStackInSlot(i))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<ItemStack> collect(Level level, BlockPos portPos, Ingredient ingredient, int amount) {
        List<ItemStack> results = new ArrayList<>();
        if (!(level.getBlockEntity(portPos) instanceof PackagePortBlockEntity port)) {
            return results;
        }

        SmartInventory inventory = port.inventory;
        int remaining = amount;
        for (int slot = 0; slot < inventory.getSlots() && remaining > 0; slot++) {
            ItemStack packageStack = inventory.getStackInSlot(slot);
            if (!PackageItem.isPackage(packageStack)) continue;

            ItemStack removed = inventory.extractItem(slot, 1, false);
            if (removed.isEmpty()) continue;

            ItemStackHandler contents = PackageItem.getContents(removed);
            for (int i = 0; i < contents.getSlots() && remaining > 0; i++) {
                ItemStack stack = contents.getStackInSlot(i);
                if (stack.isEmpty() || !ingredient.test(stack)) continue;

                int take = Math.min(stack.getCount(), remaining);
                ItemStack extracted = contents.extractItem(i, take, false);
                if (extracted.isEmpty()) continue;

                results.add(extracted);
                remaining -= extracted.getCount();
            }

            boolean empty = true;
            for (int i = 0; i < contents.getSlots(); i++) {
                if (!contents.getStackInSlot(i).isEmpty()) {
                    empty = false;
                    break;
                }
            }

            if (!empty) {
                removed.getOrCreateTag().put("Items", contents.serializeNBT());
                inventory.setStackInSlot(slot, removed);
            }
        }
        return results;
    }

    private static int count(List<ItemStack> stacks) {
        int total = 0;
        for (ItemStack stack : stacks) {
            total += stack.getCount();
        }
        return total;
    }

    private static final class StockTickerExtraction implements Extraction {
        private final BlockPos tickerPos;
        private BlockPos portPos;
        private final String address;
        private final Ingredient ingredient;
        private final List<ItemStack> collected = new ArrayList<>();
        private int remaining;
        private int age;
        private int requestCooldown;
        private boolean requested;
        private boolean loggedPackage;

        private StockTickerExtraction(BlockPos tickerPos, BlockPos portPos, String address,
                                      Ingredient ingredient, int remaining, List<ItemStack> initial) {
            this.tickerPos = tickerPos;
            this.portPos = portPos;
            this.address = address;
            this.ingredient = ingredient;
            this.remaining = remaining;
            this.collected.addAll(initial);
        }

        @Override
        public Status tick(Level level, EntityMaid maid) {
            if (remaining <= 0) {
                return Status.DONE;
            }

            BlockPos packagePort = findPortWithPackage(level, tickerPos, ingredient);
            if (packagePort != null && !packagePort.equals(portPos)) {
                MaidRestaurant.LOGGER.info("Create package for {} moved to port {}", ingredient, packagePort);
                portPos = packagePort;
                loggedPackage = false;
            }

            if (!(level.getBlockEntity(portPos) instanceof PackagePortBlockEntity)) {
                BlockPos replacement = findPort(level, tickerPos);
                if (replacement == null) {
                    MaidRestaurant.LOGGER.warn("Create package port at {} disappeared while extracting {}", portPos, ingredient);
                    return collected.isEmpty() ? Status.FAILED : Status.DONE;
                }
                MaidRestaurant.LOGGER.info("Create package port at {} disappeared, using {}", portPos, replacement);
                portPos = replacement;
                loggedPackage = false;
            }

            List<ItemStack> gained = collect(level, portPos, ingredient, remaining);
            if (!gained.isEmpty()) {
                maid.swing(InteractionHand.MAIN_HAND);
                collected.addAll(gained);
                remaining -= count(gained);
                MaidRestaurant.LOGGER.info("Picked {} x {} from Create package at {}", gained.size(), ingredient, portPos);
                if (remaining <= 0) {
                    return Status.DONE;
                }
            } else if (!loggedPackage) {
                logPackage(level);
                loggedPackage = true;
            }

            if (!requested) {
                if (requestCooldown > 0) {
                    requestCooldown--;
                } else {
                    if (request(level)) {
                        requested = true;
                        maid.swing(InteractionHand.MAIN_HAND);
                    } else {
                        requestCooldown = REQUEST_RETRY;
                    }
                }
            }

            age++;
            if (age > MAX_WAIT) {
                MaidRestaurant.LOGGER.warn("Timed out waiting for Create package {} x {} at {}", ingredient, remaining, portPos);
                return collected.isEmpty() ? Status.FAILED : Status.DONE;
            }
            return Status.RUNNING;
        }

        private boolean request(Level level) {
            if (!(level.getBlockEntity(tickerPos) instanceof StockTickerBlockEntity ticker)) {
                MaidRestaurant.LOGGER.warn("Stock ticker at {} is gone, cannot request {}", tickerPos, ingredient);
                return false;
            }

            InventorySummary summary = ticker.getRecentSummary();
            if (summary.isEmpty()) {
                summary = ticker.getAccurateSummary();
            }

            List<BigItemStack> order = new ArrayList<>();
            int left = remaining;
            for (ItemStack variant : ingredient.getItems()) {
                if (left <= 0) break;

                int stock = summary.getCountOf(variant);
                if (stock <= 0) continue;

                int take = Math.min(stock, left);
                order.add(new BigItemStack(variant.copyWithCount(1), take));
                left -= take;
            }
            if (order.isEmpty()) {
                MaidRestaurant.LOGGER.info("No Create stock for {} (summary total {})", ingredient, summary.getTotalCount());
                return false;
            }

            boolean success = ticker.broadcastPackageRequest(RequestType.PLAYER,
                    PackageOrderWithCrafts.simple(order), null, address);
            MaidRestaurant.LOGGER.info("Create package request for {} x {} -> {}: {}", ingredient, remaining, address, success);
            return success;
        }

        private void logPackage(Level level) {
            if (!(level.getBlockEntity(portPos) instanceof PackagePortBlockEntity port)) {
                return;
            }

            for (int slot = 0; slot < port.inventory.getSlots(); slot++) {
                ItemStack packageStack = port.inventory.getStackInSlot(slot);
                if (!PackageItem.isPackage(packageStack)) continue;

                ItemStackHandler contents = PackageItem.getContents(packageStack);
                List<ItemStack> stacks = new ArrayList<>();
                for (int i = 0; i < contents.getSlots(); i++) {
                    ItemStack stack = contents.getStackInSlot(i);
                    if (!stack.isEmpty()) {
                        stacks.add(stack.copy());
                    }
                }
                MaidRestaurant.LOGGER.info("Create package at {} contains {}", portPos, stacks);
                return;
            }
        }

        @Override
        public List<ItemStack> result() {
            return List.copyOf(collected);
        }

        @Override
        public BlockPos pickupPos() {
            return portPos;
        }

        @Override
        public void cancel(Level level) {
            if (collected.isEmpty()) return;
            MaidRestaurant.LOGGER.info("Canceled Create extraction, returning {} stacks to {}", collected.size(), portPos);

            if (level.getBlockEntity(portPos) instanceof PackagePortBlockEntity port) {
                for (ItemStack stack : collected) {
                    ItemStack leftover = ItemHandlerHelper.insertItemStacked(port.inventory, stack, false);
                    if (!leftover.isEmpty()) {
                        Block.popResource(level, portPos, leftover);
                    }
                }
            } else {
                for (ItemStack stack : collected) {
                    Block.popResource(level, portPos, stack);
                }
            }
            collected.clear();
        }
    }
}
