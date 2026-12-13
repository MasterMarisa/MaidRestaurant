package com.mastermarisa.maid_restaurant.api;

public interface ICompatModule {
    default void registerCookCapabilities() {}

    default void registerStorages() {}

    default void registerServeBehaviors() {}
}
