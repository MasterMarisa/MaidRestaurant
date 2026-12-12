package com.mastermarisa.maid_restaurant.core.ship;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public interface RenderPose {
    Vec3 toWorld(Vec3 local);

    Quaternionf rotation();

    float scale();
}
