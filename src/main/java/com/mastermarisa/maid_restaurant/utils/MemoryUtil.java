package com.mastermarisa.maid_restaurant.utils;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.core.ship.SpaceTracker;
import com.mastermarisa.maid_restaurant.init.ModEntities;
import com.mastermarisa.maid_restaurant.maid.behavior.TargetType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import org.jetbrains.annotations.Nullable;

public class MemoryUtil {
    public static void setWalkAndLookTargetMemories(EntityMaid maid, BlockPos walkPos, BlockPos lookPos,
                                                    float speed, int distance) {
        Brain<?> brain = maid.getBrain();
        brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new SpaceTracker(maid, walkPos), speed, distance));
        brain.setMemory(MemoryModuleType.LOOK_TARGET, new SpaceTracker(maid, lookPos.above()));
        brain.setMemory(ModEntities.WALK_TARGET.get(), new BlockPosTracker(walkPos));
    }

    public static void refreshWalkTarget(EntityMaid maid, BlockPos walkPos, float speed) {
        Brain<?> brain = maid.getBrain();
        if (brain.getMemory(MemoryModuleType.WALK_TARGET).isPresent()) {
            return;
        }
        brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new SpaceTracker(maid, walkPos), speed, 0));
    }

    public static boolean isTarget(LivingEntity entity, TargetType type) {
        return entity.getBrain().getMemory(ModEntities.TARGET_TYPE.get()).map(t -> t == type.id).orElse(false);
    }

    public static void setTarget(LivingEntity entity, PositionTracker tracker, TargetType type){
        entity.getBrain().setMemory(ModEntities.TARGET_POS.get(),tracker);
        entity.getBrain().setMemory(ModEntities.TARGET_TYPE.get(),type.id);
    }

    public static void removeTarget(LivingEntity entity){
        entity.getBrain().eraseMemory(ModEntities.TARGET_POS.get());
        entity.getBrain().eraseMemory(ModEntities.TARGET_TYPE.get());
    }

    public static <T> void setIfAbsent(LivingEntity entity, MemoryModuleType<T> moduleType, T value) {
        Brain<?> brain = entity.getBrain();
        if (brain.getMemory(moduleType).isEmpty()) {
            brain.setMemory(moduleType, value);
        }
    }

    @Nullable
    public static BlockPos getTargetPos(LivingEntity entity) {
        return entity.getBrain().getMemory(ModEntities.TARGET_POS.get())
                .map(PositionTracker::currentBlockPosition)
                .orElse(null);
    }

    @Nullable
    public static BlockPos getWalkTarget(LivingEntity entity) {
        return entity.getBrain().getMemory(ModEntities.WALK_TARGET.get())
                .map(PositionTracker::currentBlockPosition)
                .orElse(null);
    }
}
