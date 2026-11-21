package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.advancements.rewards.GivePatchouliBookConfigTrigger;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ModTriggers {
    DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, MaidRestaurant.MOD_ID);

    DeferredHolder<CriterionTrigger<?>, GivePatchouliBookConfigTrigger> GIVE_PATCHOULI_BOOK_CONFIG =
            TRIGGERS.register("give_patchouli_book_config", GivePatchouliBookConfigTrigger::new);

    static GivePatchouliBookConfigTrigger givePatchouliBook() {
        return GIVE_PATCHOULI_BOOK_CONFIG.get();
    }
}
