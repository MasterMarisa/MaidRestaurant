package com.mastermarisa.maid_restaurant.core.request;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.Event;

import java.util.UUID;

public class RestaurantOrdersChangedEvent extends Event {
    private final ServerLevel level;
    private final UUID restaurant;

    public RestaurantOrdersChangedEvent(ServerLevel level, UUID restaurant) {
        this.level = level;
        this.restaurant = restaurant;
    }

    public ServerLevel getLevel() {
        return this.level;
    }

    public UUID getRestaurant() {
        return this.restaurant;
    }
}
