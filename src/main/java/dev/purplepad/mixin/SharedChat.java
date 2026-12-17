package dev.purplepad.mixin;

import com.nucleus.client.NucleusClient;
import com.nucleus.client.TerrorStacks;
import dev.purplepad.KcaEdition;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ClientPacketListener.class, priority=1200)
public abstract class SharedChat {
    @Inject(method="handleSystemChat", at=@At("HEAD"))
    private void kca$readChat(ClientboundSystemChatPacket packet, CallbackInfo ci){
        if(!Minecraft.getInstance().isSameThread())return;
        if(packet.overlay()){
            kca$bar(packet.content().getString());
        }else if(KcaEdition.NUCLEUS || KcaEdition.DUNGEONS || KcaEdition.CHAT || KcaEdition.GENERAL)
            NucleusClient.dispatchGameMessage(packet.content().getString());
    }

    @Inject(method="setActionBarText", at=@At("HEAD"))
    private void kca$armorStacks(ClientboundSetActionBarTextPacket packet, CallbackInfo ci){
        if(Minecraft.getInstance().isSameThread()) kca$bar(packet.text().getString());
    }

    @org.spongepowered.asm.mixin.Unique
    private static void kca$bar(String text){
        if(KcaEdition.DUNGEONS)dev.purplepad.CombatDisplay.actionBar(text);
        if(KcaEdition.NUCLEUS || KcaEdition.KUUDRA)TerrorStacks.onActionBar(text);
    }
}
