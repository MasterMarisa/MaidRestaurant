package com.mastermarisa.maid_restaurant.guard;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CompatGuard {
    private static final Logger LOGGER = MaidRestaurant.LOGGER;
    private static final Map<String, ModuleStat> MODULE_STATS = new LinkedHashMap<>();
    private static final Set<UnavailableEntry> UNAVAILABLE_ENTRIES = Collections.synchronizedSet(new LinkedHashSet<>());

    private CompatGuard() {
    }

    public static void recordUnavailable(@Nullable UnavailableEntry entry) {
        if (entry == null) {
            return;
        }
        UNAVAILABLE_ENTRIES.add(entry);
    }

    public static List<UnavailableEntry> unavailableEntries() {
        synchronized (UNAVAILABLE_ENTRIES) {
            return new ArrayList<>(UNAVAILABLE_ENTRIES);
        }
    }

    public static void rethrowIfFatal(Throwable throwable) {
        if (throwable instanceof VirtualMachineError
                || throwable instanceof ThreadDeath
                || throwable instanceof InterruptedException) {
            CompatGuard.<RuntimeException>throwUnchecked(throwable);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void throwUnchecked(Throwable throwable) throws T {
        throw (T) throwable;
    }

    public static void reject(String owner, String action, Throwable throwable, UnavailableEntry entry) {
        LOGGER.error("Ignoring compat entry {}: failed to {} so it stayed unregistered.", owner, action, throwable);
        recordUnavailable(entry);
    }

    public static void warnFallback(String owner, String action, Throwable throwable) {
        LOGGER.warn("Compat entry {}: failed to {}; falling back to the default value. Cause: {}",
                owner, action, throwable.toString());
    }

    static void logQuarantine(String owner, String action, Throwable throwable) {
        LOGGER.error("Disabled compat entry {} because {} threw. "
                        + "Its recipes / storages / serve targets are skipped until the game restarts. Cause: {}",
                owner, action, throwable.toString(), throwable);
    }

    static void broadcastQuarantine(UnavailableEntry entry) {
        recordUnavailable(entry);
        try {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null || server.getPlayerList().getPlayers().isEmpty()) {
                return;
            }
            server.execute(() -> server.getPlayerList()
                    .broadcastSystemMessage(CompatNotice.build(List.of(entry)), false));
        } catch (Throwable throwable) {
            rethrowIfFatal(throwable);
            LOGGER.warn("Failed to broadcast the compat failure message for {}: {}",
                    entry.logName(), throwable.toString());
        }
    }

    public static String modDisplayName(String modId) {
        try {
            return ModList.get().getModContainerById(modId)
                    .map(container -> container.getModInfo().getDisplayName())
                    .orElse(modId);
        } catch (Throwable throwable) {
            rethrowIfFatal(throwable);
            return modId;
        }
    }

    public static synchronized void moduleRegistered(String module, String label, UnavailableEntry.Kind kind) {
        stat(module).registered++;
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Compat {} registered {} ({})", module, label, kind.logName());
        }
    }

    public static synchronized void moduleSkipped(String module, String label, UnavailableEntry.Kind kind,
                                                  @Nullable Throwable throwable) {
        stat(module).skipped++;
        recordUnavailable(UnavailableEntry.of(kind, label));
        if (throwable == null) {
            LOGGER.warn("Skipping compat {} ({}) of {}; see the previous log line for the reason.",
                    kind.logName(), label, module);
        } else {
            LOGGER.error("Skipping compat {} ({}) of {}: {}", kind.logName(), label, module,
                    throwable.toString(), throwable);
        }
    }

    public static synchronized void moduleFailed(String module, String phase, UnavailableEntry entry,
                                                 Throwable throwable) {
        stat(module).skipped++;
        recordUnavailable(entry);
        LOGGER.error("Compat module {} failed during {}; the rest of this phase is skipped.", module, phase, throwable);
    }

    public static synchronized void logSummary(int moduleCount) {
        int registered = 0;
        int skipped = 0;
        for (ModuleStat stat : MODULE_STATS.values()) {
            registered += stat.registered;
            skipped += stat.skipped;
        }

        LOGGER.info("Compat: {} module(s) loaded, {} entr{} registered, {} skipped.",
                moduleCount, registered, registered == 1 ? "y" : "ies", skipped);
        for (Map.Entry<String, ModuleStat> entry : MODULE_STATS.entrySet()) {
            ModuleStat stat = entry.getValue();
            if (stat.skipped > 0) {
                LOGGER.warn("Compat {}: {} registered, {} skipped.", entry.getKey(), stat.registered, stat.skipped);
            } else if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Compat {}: {} registered.", entry.getKey(), stat.registered);
            }
        }
    }

    private static ModuleStat stat(String module) {
        return MODULE_STATS.computeIfAbsent(module, key -> new ModuleStat());
    }

    private static final class ModuleStat {
        private int registered;
        private int skipped;
    }
}
