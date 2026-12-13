package com.mastermarisa.maid_restaurant.event;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.guard.CompatNotice;
import com.mastermarisa.maid_restaurant.guard.UnavailableEntry;
import com.mastermarisa.maid_restaurant.init.ModTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class EnterServerEvent {
    @SubscribeEvent
    public static void onAttachCapabilityEvent(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer serverPlayer) {
            ModTriggers.GIVE_PATCHOULI_BOOK_CONFIG.trigger(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) {
            return;
        }

        List<UnavailableEntry> unavailable = CompatGuard.unavailableEntries();
        if (unavailable.isEmpty()) {
            return;
        }
        serverPlayer.sendSystemMessage(CompatNotice.build(unavailable));
        MaidRestaurant.LOGGER.info("Compat: notified {} about {} unavailable compat entr{}: {}",
                serverPlayer.getGameProfile().getName(), unavailable.size(),
                unavailable.size() == 1 ? "y" : "ies",
                unavailable.stream().map(UnavailableEntry::logName).toList());
    }
}
