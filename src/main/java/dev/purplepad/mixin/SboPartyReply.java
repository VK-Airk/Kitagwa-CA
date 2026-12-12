package dev.purplepad.mixin;

import dev.purplepad.PartyChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.sbo.mod.utils.chat.Chat",remap=false)
abstract class SboPartyReply {
    // Match only known signatures. Kotlin is optional, so coerce its callback types.
    @Inject(method="pc(Ljava/lang/String;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function1;Lkotlin/jvm/functions/Function0;)V",
            at=@At("HEAD"),cancellable=true,require=0)
    private void kca$routeQueued(String text, @Coerce Object condition, @Coerce Object formatter,
                                 @Coerce Object onSent, CallbackInfo ci){
        if(PartyChat.captureReply(text))ci.cancel();
    }
    @Inject(method="pc(Ljava/lang/String;)V",at=@At("HEAD"),cancellable=true,require=0)
    private void kca$route(String text, CallbackInfo ci){
        if(PartyChat.captureReply(text))ci.cancel();
    }
}
