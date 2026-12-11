package com.nucleus.client.mixin;

import com.nucleus.client.JackpotAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="org.polyfrost.oneconfig.internal.ui.compose.OneConfigComposeHooks$Toasts", remap=false)
abstract class OneConfigRewardToasts {
    @Inject(method="getVisible", at=@At("HEAD"), cancellable=true, require=0)
    private void nucleus$hideDuringReward(CallbackInfoReturnable<Boolean> result) {
        if (JackpotAnimation.cinematicActive()) result.setReturnValue(false);
    }
}
