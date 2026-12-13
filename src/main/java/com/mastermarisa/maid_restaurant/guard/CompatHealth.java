package com.mastermarisa.maid_restaurant.guard;

public final class CompatHealth {
    private final String owner;
    private final UnavailableEntry entry;
    private volatile boolean quarantined;

    public CompatHealth(String owner, UnavailableEntry entry) {
        this.owner = owner;
        this.entry = entry;
    }

    public boolean isQuarantined() {
        return quarantined;
    }

    public boolean failure(String action, Throwable throwable) {
        synchronized (this) {
            if (quarantined) {
                return false;
            }
            quarantined = true;
        }
        CompatGuard.logQuarantine(owner, action, throwable);
        CompatGuard.broadcastQuarantine(entry);
        return true;
    }
}
