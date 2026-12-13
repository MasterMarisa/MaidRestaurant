package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import com.mastermarisa.maid_restaurant.core.serve.ServeBehaviorRegistry;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.guard.UnavailableEntry;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class CompatRegistrar {
    private CompatRegistrar() {
    }

    public static void cook(String label, Supplier<ICookCapability> factory) {
        register(label, UnavailableEntry.Kind.COOK, factory, CookCapabilityRegistry::tryRegister);
    }

    public static void storage(String label, Supplier<IMaidStorage> factory) {
        register(label, UnavailableEntry.Kind.STORAGE, factory, MaidStorageRegistry::tryRegister);
    }

    public static void serve(String label, Supplier<IServeBehavior> factory) {
        register(label, UnavailableEntry.Kind.SERVE, factory, ServeBehaviorRegistry::tryRegister);
    }

    private static <T> void register(String label, UnavailableEntry.Kind kind, Supplier<T> factory, Sink<T> sink) {
        String module = moduleOf(label);

        T instance;
        try {
            instance = factory.get();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.moduleSkipped(module, label, kind, throwable);
            return;
        }

        if (instance == null) {
            CompatGuard.moduleSkipped(module, label, kind,
                    new IllegalStateException("compat factory returned null"));
            return;
        }

        boolean registered;
        try {
            registered = sink.accept(instance);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            CompatGuard.moduleSkipped(module, label, kind, throwable);
            return;
        }

        if (registered) {
            CompatGuard.moduleRegistered(module, label, kind);
        } else {
            CompatGuard.moduleSkipped(module, label, kind, null);
        }
    }

    private static String moduleOf(String label) {
        int separator = label.indexOf(':');
        return separator > 0 ? label.substring(0, separator) : label;
    }

    @FunctionalInterface
    private interface Sink<T> {
        boolean accept(@Nullable T value);
    }
}
