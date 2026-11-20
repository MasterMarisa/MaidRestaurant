package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.advancements.rewards.GivePatchouliBookConfigTrigger;
import net.minecraft.advancements.CriteriaTriggers;

public class ModTriggers {
    public static GivePatchouliBookConfigTrigger GIVE_PATCHOULI_BOOK_CONFIG;

    public ModTriggers() {
    }

    public static void init() {
        GIVE_PATCHOULI_BOOK_CONFIG = CriteriaTriggers.register(new GivePatchouliBookConfigTrigger());
    }
}
