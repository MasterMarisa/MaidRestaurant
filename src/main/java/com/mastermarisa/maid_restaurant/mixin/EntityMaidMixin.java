package com.mastermarisa.maid_restaurant.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityMaid.class)
public abstract class EntityMaidMixin {
    @Inject(method = "isWithinRestriction(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void maidRestaurant$ignoreRestrictionOnShip(final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
        if (SpaceSupport.isOnShip((EntityMaid) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
