package com.mastermarisa.maid_restaurant.advancements.rewards;

import com.google.gson.JsonObject;
import com.mastermarisa.maid_restaurant.config.CommonConfig;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;


public class GivePatchouliBookConfigTrigger extends SimpleCriterionTrigger<GivePatchouliBookConfigTrigger.Instance> {
    public static final ResourceLocation ID = new ResourceLocation("maid_restaurant","give_patchouli_book_config");

    public GivePatchouliBookConfigTrigger() {
    }

    protected Instance createInstance(JsonObject json, ContextAwarePredicate entityPredicate, DeserializationContext conditionsParser) {
        return new Instance(entityPredicate);
    }

    public ResourceLocation getId() { return ID; }

    public void trigger(ServerPlayer serverPlayer) {
        super.trigger(serverPlayer, (instance) -> CommonConfig.GIVE_PATCHOULI_BOOK.get());
    }

    public static class Instance extends AbstractCriterionTriggerInstance {
        public Instance(ContextAwarePredicate player) {
            super(GivePatchouliBookConfigTrigger.ID, player);
        }
    }
}
