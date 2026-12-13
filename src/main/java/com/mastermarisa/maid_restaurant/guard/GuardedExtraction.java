package com.mastermarisa.maid_restaurant.guard;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage.Extraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

final class GuardedExtraction implements Extraction {
    private final Extraction delegate;
    private final GuardedStorage storage;

    private GuardedExtraction(Extraction delegate, GuardedStorage storage) {
        this.delegate = delegate;
        this.storage = storage;
    }

    @Nullable
    static Extraction wrap(@Nullable Extraction extraction, GuardedStorage storage) {
        if (extraction == null) {
            return null;
        }
        if (extraction instanceof GuardedExtraction guarded) {
            return guarded;
        }
        return new GuardedExtraction(extraction, storage);
    }

    @Override
    public Status tick(Level level, EntityMaid maid) {
        if (storage.isQuarantined()) {
            return Status.FAILED;
        }
        try {
            Status status = delegate.tick(level, maid);
            return status == null ? Status.FAILED : status;
        } catch (Throwable throwable) {
            storage.fail("extraction tick", throwable);
            return Status.FAILED;
        }
    }

    @Override
    public List<ItemStack> result() {
        if (storage.isQuarantined()) {
            return List.of();
        }
        try {
            List<ItemStack> result = delegate.result();
            if (result == null || result.isEmpty()) {
                return List.of();
            }
            return result.stream().filter(stack -> stack != null && !stack.isEmpty()).toList();
        } catch (Throwable throwable) {
            storage.fail("extraction result", throwable);
            return List.of();
        }
    }

    @Override
    @Nullable
    public BlockPos pickupPos() {
        if (storage.isQuarantined()) {
            return null;
        }
        try {
            return delegate.pickupPos();
        } catch (Throwable throwable) {
            storage.fail("extraction pickupPos", throwable);
            return null;
        }
    }

    @Override
    public void cancel(Level level) {
        if (storage.isQuarantined()) {
            return;
        }
        try {
            delegate.cancel(level);
        } catch (Throwable throwable) {
            storage.fail("extraction cancel", throwable);
        }
    }
}
