package com.tr4nce.rabbitcore.mixin;

import com.tr4nce.rabbitcore.event.RestrictedFlightEvents;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class FlightLandingMixin {
    @Inject(method = "doCheckFallDamage", at = @At("TAIL"))
    private void rabbitcore$endFlightAttemptOnLanding(double x, double y, double z, boolean onGround,
                                                      CallbackInfo callback) {
        if (onGround) {
            RestrictedFlightEvents.onLanding((ServerPlayer) (Object) this, y);
        }
    }
}
