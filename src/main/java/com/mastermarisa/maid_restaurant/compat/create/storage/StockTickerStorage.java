package com.mastermarisa.maid_restaurant.compat.create.storage;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.IMaidStorage.BatchRequest;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.foundation.item.ItemHelper;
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
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StockTickerStorage implements IMaidStorage {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("create", "stock_ticker");
    private static final int SEARCH_RADIUS = 32;
    private static final int SEARCH_HEIGHT = 16;
    private static final int MAX_WAIT = 20 * 600;
    private static final int REQUEST_RETRY = 20;
    private static final int PORT_POLL_INTERVAL = 10;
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
        return beginExtractBatch(level, pos, List.of(new BatchRequest(ingredient, amount)));
    }

    @Override
    public Extraction beginExtractBatch(Level level, BlockPos pos, List<BatchRequest> requests) {
        if (!(level.getBlockEntity(pos) instanceof StockTickerBlockEntity ticker)) {
            return Extraction.failed();
        }
        if (!ticker.isKeeperPresent()) {
            return Extraction.failed();
        }

        List<BlockPos> ports = findPorts(level, pos);
        BlockPos portPos = choosePort(level, ports, null, pos);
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

        List<RequestState> states = new ArrayList<>();
        for (BatchRequest request : requests) {
            if (!request.ingredient().isEmpty() && request.amount() > 0) {
                states.add(new RequestState(request));
            }
        }
        if (states.isEmpty()) {
            return Extraction.failed();
        }

        List<ItemStack> initial = collect(level, portPos, states);
        if (remaining(states) <= 0) {
            return Extraction.completed(initial);
        }

        MaidRestaurant.LOGGER.info("Create stock extraction for {} items: ticker={}, port={}, address={}",
                states.size(), pos, portPos, address);
        return new StockTickerExtraction(pos, portPos, address.trim(), ports, states, initial);
    }

    private static List<BlockPos> findPorts(Level level, BlockPos tickerPos) {
        List<BlockPos> ports = new ArrayList<>();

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
                    ports.add(pos.immutable());
                }
            }
        }
        return ports;
    }

    @Nullable
    private static BlockPos choosePort(Level level, List<BlockPos> ports, @Nullable String address, BlockPos tickerPos) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        boolean bestHasTarget = true;

        for (BlockPos pos : ports) {
            if (!(level.getBlockEntity(pos) instanceof PackagePortBlockEntity port)) continue;
            if (!port.acceptsPackages) continue;
            if (port.addressFilter == null || port.addressFilter.isBlank()) continue;
            if (address != null && !port.addressFilter.trim().equals(address)) continue;

            boolean hasTarget = port.target != null;
            double distance = pos.distSqr(tickerPos);
            if (best == null
                    || (bestHasTarget && !hasTarget)
                    || (bestHasTarget == hasTarget && distance < bestDistance)) {
                bestDistance = distance;
                bestHasTarget = hasTarget;
                best = pos;
            }
        }
        return best;
    }

    @Nullable
    private static BlockPos findPortWithPackage(Level level, List<BlockPos> ports, String address,
                                                List<RequestState> states, BlockPos current,
                                                BlockPos tickerPos) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos pos : ports) {
            if (pos.equals(current)) continue;
            if (!(level.getBlockEntity(pos) instanceof PackagePortBlockEntity port)) continue;
            if (!port.acceptsPackages) continue;
            if (port.addressFilter == null || !port.addressFilter.trim().equals(address)) continue;
            if (!hasPackage(port, states)) continue;

            double distance = pos.distSqr(tickerPos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos;
            }
        }
        return best;
    }

    private static boolean hasPackage(PackagePortBlockEntity port, List<RequestState> states) {
        for (int slot = 0; slot < port.inventory.getSlots(); slot++) {
            ItemStack packageStack = port.inventory.getStackInSlot(slot);
            if (!PackageItem.isPackage(packageStack)) continue;

            ItemStackHandler contents = PackageItem.getContents(packageStack);
            for (int i = 0; i < contents.getSlots(); i++) {
                ItemStack stack = contents.getStackInSlot(i);
                if (stack.isEmpty()) continue;

                for (RequestState state : states) {
                    if (state.remaining > 0 && state.request.ingredient().test(stack)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static List<ItemStack> collect(Level level, BlockPos portPos, List<RequestState> states) {
        List<ItemStack> results = new ArrayList<>();
        if (!(level.getBlockEntity(portPos) instanceof PackagePortBlockEntity port)) {
            return results;
        }

        SmartInventory inventory = port.inventory;
        for (int slot = 0; slot < inventory.getSlots() && remaining(states) > 0; slot++) {
            ItemStack packageStack = inventory.getStackInSlot(slot);
            if (!PackageItem.isPackage(packageStack)) continue;

            ItemStack removed = inventory.extractItem(slot, 1, false);
            if (removed.isEmpty()) continue;

            ItemStackHandler contents = PackageItem.getContents(removed);
            for (int i = 0; i < contents.getSlots() && remaining(states) > 0; i++) {
                ItemStack stack = contents.getStackInSlot(i);
                if (stack.isEmpty()) continue;

                RequestState state = findState(states, stack);
                if (state == null) continue;

                int take = Math.min(stack.getCount(), state.remaining);
                ItemStack extracted = contents.extractItem(i, take, false);
                if (extracted.isEmpty()) continue;

                results.add(extracted);
                state.remaining -= extracted.getCount();
            }

            boolean empty = true;
            for (int i = 0; i < contents.getSlots(); i++) {
                if (!contents.getStackInSlot(i).isEmpty()) {
                    empty = false;
                    break;
                }
            }

            if (!empty) {
                removed.set(AllDataComponents.PACKAGE_CONTENTS, ItemHelper.containerContentsFromHandler(contents));
                inventory.setStackInSlot(slot, removed);
            }
        }
        return results;
    }

    @Nullable
    private static RequestState findState(List<RequestState> states, ItemStack stack) {
        for (RequestState state : states) {
            if (state.remaining > 0 && state.request.ingredient().test(stack)) {
                return state;
            }
        }
        return null;
    }

    private static int remaining(List<RequestState> states) {
        int total = 0;
        for (RequestState state : states) {
            total += state.remaining;
        }
        return total;
    }

    private static final class RequestState {
        private final BatchRequest request;
        private int remaining;

        private RequestState(BatchRequest request) {
            this.request = request;
            this.remaining = request.amount();
        }
    }

    private static final class StockTickerExtraction implements Extraction {
        private final BlockPos tickerPos;
        private BlockPos portPos;
        private final String address;
        private final List<BlockPos> ports;
        private final List<RequestState> states;
        private final List<ItemStack> collected = new ArrayList<>();
        private int age;
        private int requestCooldown;
        private int pollCooldown = PORT_POLL_INTERVAL;
        private boolean requested;
        private boolean loggedPackage;

        private StockTickerExtraction(BlockPos tickerPos, BlockPos portPos, String address,
                                      List<BlockPos> ports, List<RequestState> states, List<ItemStack> initial) {
            this.tickerPos = tickerPos;
            this.portPos = portPos;
            this.address = address;
            this.ports = ports;
            this.states = states;
            this.collected.addAll(initial);
        }

        @Override
        public Status tick(Level level, EntityMaid maid) {
            if (remaining(states) <= 0) {
                return Status.DONE;
            }

            if (pollCooldown > 0) {
                pollCooldown--;
            }
            if (pollCooldown == 0) {
                pollCooldown = PORT_POLL_INTERVAL;

                if (!(level.getBlockEntity(portPos) instanceof PackagePortBlockEntity)) {
                    BlockPos replacement = choosePort(level, ports, address, tickerPos);
                    if (replacement == null) {
                        MaidRestaurant.LOGGER.warn("Create package port at {} disappeared while extracting", portPos);
                        return collected.isEmpty() ? Status.FAILED : Status.DONE;
                    }
                    MaidRestaurant.LOGGER.info("Create package port at {} disappeared, using {}", portPos, replacement);
                    portPos = replacement;
                    loggedPackage = false;
                }

                List<ItemStack> gained = collect(level, portPos, states);
                if (!gained.isEmpty()) {
                    maid.swing(InteractionHand.MAIN_HAND);
                    collected.addAll(gained);
                    MaidRestaurant.LOGGER.info("Picked {} items from Create package at {}", gained.size(), portPos);
                    if (remaining(states) <= 0) {
                        return Status.DONE;
                    }
                } else {
                    BlockPos packagePort = findPortWithPackage(level, ports, address, states, portPos, tickerPos);
                    if (packagePort != null) {
                        MaidRestaurant.LOGGER.info("Create package for requested items moved to port {}", packagePort);
                        portPos = packagePort;
                        loggedPackage = false;

                        gained = collect(level, portPos, states);
                        if (!gained.isEmpty()) {
                            maid.swing(InteractionHand.MAIN_HAND);
                            collected.addAll(gained);
                            MaidRestaurant.LOGGER.info("Picked {} items from Create package at {}", gained.size(), portPos);
                            if (remaining(states) <= 0) {
                                return Status.DONE;
                            }
                        }
                    } else if (!loggedPackage) {
                        logPackage(level);
                        loggedPackage = true;
                    }
                }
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
                MaidRestaurant.LOGGER.warn("Timed out waiting for Create package at {}", portPos);
                return collected.isEmpty() ? Status.FAILED : Status.DONE;
            }
            return Status.RUNNING;
        }

        private boolean request(Level level) {
            if (!(level.getBlockEntity(tickerPos) instanceof StockTickerBlockEntity ticker)) {
                MaidRestaurant.LOGGER.warn("Stock ticker at {} is gone, cannot request items", tickerPos);
                return false;
            }

            InventorySummary summary = ticker.getRecentSummary();
            if (summary.isEmpty()) {
                summary = ticker.getAccurateSummary();
            }

            List<BigItemStack> order = new ArrayList<>();
            for (RequestState state : states) {
                int left = state.remaining;
                if (left <= 0) continue;

                for (ItemStack variant : state.request.ingredient().getItems()) {
                    if (left <= 0) break;

                    int stock = summary.getCountOf(variant);
                    if (stock <= 0) continue;

                    int take = Math.min(stock, left);
                    order.add(new BigItemStack(variant.copyWithCount(1), take));
                    left -= take;
                }
            }
            if (order.isEmpty()) {
                MaidRestaurant.LOGGER.info("No Create stock for requested items (summary total {})", summary.getTotalCount());
                return false;
            }

            boolean success = ticker.broadcastPackageRequest(RequestType.PLAYER,
                    PackageOrderWithCrafts.simple(order), null, address);
            MaidRestaurant.LOGGER.info("Create package request for {} items -> {}: {}", order.size(), address, success);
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
