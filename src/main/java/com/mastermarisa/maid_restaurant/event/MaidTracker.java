package com.mastermarisa.maid_restaurant.event;

import com.github.tartaricacid.touhoulittlemaid.api.event.MaidTaskEnableEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModEntities;
import com.mastermarisa.maid_restaurant.maid.behavior.base.CheckRateHelper;
import com.mastermarisa.maid_restaurant.utils.BlockUsageUtil;
import com.mastermarisa.maid_restaurant.utils.ChatBubbleUtil;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class MaidTracker {
    @SubscribeEvent
    public static void onMaidLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        if (!(event.getEntity() instanceof EntityMaid maid)) {
            return;
        }
        maid.getBrain().getMemory(ModEntities.TARGET_POS.get()).ifPresent(p -> {
            BlockUsageUtil.remove(maid.level(), p.currentBlockPosition(), maid.getUUID());
        });
        CheckRateHelper.clear(maid.getUUID());
        ChatBubbleUtil.clear(maid.getUUID());
    }

    @SubscribeEvent
    public static void onMaidTaskEnable(MaidTaskEnableEvent event) {
        EntityMaid maid = event.getEntityMaid();
        maid.getBrain().getMemory(ModEntities.TARGET_POS.get()).ifPresent(p -> {
            BlockUsageUtil.remove(maid.level(), p.currentBlockPosition(), maid.getUUID());
        });
    }
}
