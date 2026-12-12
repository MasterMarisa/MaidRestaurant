package com.mastermarisa.maid_restaurant.maid;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.SchedulePos;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.core.BlockPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public final class MaidShipAnchor {
    private static final int INTERVAL = 20;
    private static final int RESTRICT_RADIUS = 64;

    private MaidShipAnchor() {
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid)) return;
        if (maid.level().isClientSide()) return;
        if (maid.tickCount % INTERVAL != 0) return;
        update(maid);
    }

    private static void update(EntityMaid maid) {
        if (!maid.isHomeModeEnable() || !hasRestaurantLicense(maid)) {
            return;
        }

        SchedulePos schedule = maid.getSchedulePos();
        BlockPos anchor = maid.blockPosition();

        schedule.setWorkPos(anchor);
        schedule.setIdlePos(anchor);
        schedule.setSleepPos(anchor);
        maid.restrictTo(anchor, RESTRICT_RADIUS);
    }

    private static boolean hasRestaurantLicense(EntityMaid maid) {
        return !ChefScheduler.getChefLicense(maid).isEmpty()
                || !WaiterScheduler.getWaiterLicense(maid).isEmpty();
    }
}