package com.mastermarisa.maid_restaurant.guard;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

public final class GuardedServeBehavior implements IServeBehavior, GuardedEntry {
    private static final int DEFAULT_PRIORITY = 5;

    private final IServeBehavior delegate;
    private final CompatHealth health;
    private final ResourceLocation id;
    private final int priority;

    private GuardedServeBehavior(IServeBehavior delegate, ResourceLocation id, int priority) {
        this.delegate = delegate;
        this.health = new CompatHealth("serve behavior " + id, UnavailableEntry.serve(id));
        this.id = id;
        this.priority = priority;
    }

    @Nullable
    public static IServeBehavior wrap(@Nullable IServeBehavior behavior) {
        if (behavior == null) {
            return null;
        }
        if (behavior instanceof GuardedServeBehavior guarded) {
            return guarded;
        }

        String owner = "serve behavior " + behavior.getClass().getName();
        ResourceLocation id;
        try {
            id = behavior.getID();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.reject(owner, "resolve its id", throwable,
                    UnavailableEntry.unknown(UnavailableEntry.Kind.SERVE, behavior.getClass().getSimpleName()));
            return null;
        }
        if (id == null) {
            CompatGuard.reject(owner, "resolve its id", new IllegalStateException("getID() returned null"),
                    UnavailableEntry.unknown(UnavailableEntry.Kind.SERVE, behavior.getClass().getSimpleName()));
            return null;
        }

        int priority;
        try {
            priority = behavior.getPriority();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.warnFallback(owner, "resolve its priority", throwable);
            priority = DEFAULT_PRIORITY;
        }
        return new GuardedServeBehavior(behavior, id, priority);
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
    public boolean isValidTarget(ServerLevel level, BlockPos pos, ItemStack dish) {
        if (health.isQuarantined()) {
            return false;
        }
        try {
            return delegate.isValidTarget(level, pos, dish);
        } catch (Throwable throwable) {
            fail("isValidTarget", throwable);
            return false;
        }
    }

    @Override
    public int serve(ServerLevel level, EntityMaid maid, BlockPos pos, Ingredient dish, int amount) {
        if (health.isQuarantined()) {
            return 0;
        }
        try {
            int served = delegate.serve(level, maid, pos, dish, amount);
            return Math.max(0, Math.min(served, amount));
        } catch (Throwable throwable) {
            fail("serve", throwable);
            return 0;
        }
    }

    private void fail(String action, Throwable throwable) {
        CompatGuard.rethrowIfFatal(throwable);
        health.failure(action, throwable);
    }
}
