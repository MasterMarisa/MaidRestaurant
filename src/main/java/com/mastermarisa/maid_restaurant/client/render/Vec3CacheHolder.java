package com.mastermarisa.maid_restaurant.client.render;

import net.minecraft.world.phys.Vec3;

public class Vec3CacheHolder {
    private Vec3 cache;

    public Vec3 lerpTo(Vec3 target, double t) {
        cache = cache == null ? target : new Vec3(
                cache.x + (target.x - cache.x) * t,
                cache.y + (target.y - cache.y) * t,
                cache.z + (target.z - cache.z) * t);
        return cache;
    }
}
