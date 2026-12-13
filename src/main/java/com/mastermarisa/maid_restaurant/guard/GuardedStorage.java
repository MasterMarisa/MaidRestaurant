package com.mastermarisa.maid_restaurant.guard;

import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class GuardedStorage implements IMaidStorage, GuardedEntry {
    private static final int DEFAULT_PRIORITY = 5;

    private final IMaidStorage delegate;
    private final CompatHealth health;
    private final ResourceLocation id;
    private final int priority;

    private GuardedStorage(IMaidStorage delegate, ResourceLocation id, int priority) {
        this.delegate = delegate;
        this.health = new CompatHealth("storage " + id, UnavailableEntry.storage(id));
        this.id = id;
        this.priority = priority;
    }

    @Nullable
    public static IMaidStorage wrap(@Nullable IMaidStorage storage) {
        if (storage == null) {
            return null;
        }
        if (storage instanceof GuardedStorage guarded) {
            return guarded;
        }

        String owner = "storage " + storage.getClass().getName();
        ResourceLocation id;
        try {
            id = storage.getID();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.reject(owner, "resolve its id", throwable,
                    UnavailableEntry.unknown(UnavailableEntry.Kind.STORAGE, storage.getClass().getSimpleName()));
            return null;
        }
        if (id == null) {
            CompatGuard.reject(owner, "resolve its id", new IllegalStateException("getID() returned null"),
                    UnavailableEntry.unknown(UnavailableEntry.Kind.STORAGE, storage.getClass().getSimpleName()));
            return null;
        }

        int priority;
        try {
            priority = storage.getPriority();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.warnFallback(owner, "resolve its priority", throwable);
            priority = DEFAULT_PRIORITY;
        }
        return new GuardedStorage(storage, id, priority);
    }

    @Override
    public boolean isQuarantined() {
        return health.isQuarantined();
    }

    @Override
    public ResourceLocation getID() {
        return id;
    }

    @Override
    public int getPriority() {
        return priority;
    }

    @Override
    public boolean isValid(Level level, BlockPos pos) {
        if (health.isQuarantined()) {
            return false;
        }
        try {
            return delegate.isValid(level, pos);
        } catch (Throwable throwable) {
            fail("isValid", throwable);
            return false;
        }
    }

    @Override
    public ItemStack insert(Level level, BlockPos pos, ItemStack stack, boolean simulate) {
        if (health.isQuarantined()) {
            return stack;
        }
        try {
            ItemStack leftover = delegate.insert(level, pos, stack, simulate);
            return leftover == null ? stack : leftover;
        } catch (Throwable throwable) {
            fail("insert", throwable);
            return stack;
        }
    }

    @Override
    public int count(Level level, BlockPos pos, Ingredient ingredient) {
        if (health.isQuarantined()) {
            return 0;
        }
        try {
            int count = delegate.count(level, pos, ingredient);
            return Math.max(0, count);
        } catch (Throwable throwable) {
            fail("count", throwable);
            return 0;
        }
    }

    @Override
    public Extraction beginExtract(Level level, BlockPos pos, Ingredient ingredient, int amount) {
        if (health.isQuarantined()) {
            return Extraction.failed();
        }
        try {
            Extraction extraction = delegate.beginExtract(level, pos, ingredient, amount);
            return GuardedExtraction.wrap(extraction, this);
        } catch (Throwable throwable) {
            fail("beginExtract", throwable);
            return Extraction.failed();
        }
    }

    @Override
    public Extraction beginExtractBatch(Level level, BlockPos pos, List<BatchRequest> requests) {
        if (health.isQuarantined()) {
            return Extraction.failed();
        }
        try {
            Extraction extraction = delegate.beginExtractBatch(level, pos, requests);
            return extraction == null ? null : GuardedExtraction.wrap(extraction, this);
        } catch (Throwable throwable) {
            fail("beginExtractBatch", throwable);
            return Extraction.failed();
        }
    }

    void fail(String action, Throwable throwable) {
        CompatGuard.rethrowIfFatal(throwable);
        health.failure(action, throwable);
    }
}
