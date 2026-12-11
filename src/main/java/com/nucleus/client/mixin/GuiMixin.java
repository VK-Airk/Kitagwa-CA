package com.nucleus.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.nucleus.NucleusMod;
import com.nucleus.client.JackpotAnimation;
import com.nucleus.client.JackpotHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
public class GuiMixin {
    // Gate the entire HUD block. OneConfig submits its widgets after the vanilla call inside it.
    @ModifyVariable(method="extractRenderState", at=@At(value="LOAD", ordinal=0), index=2)
    private boolean nucleus$cinematicHud(boolean renderHud, @Local GuiGraphicsExtractor gfx) {
        if (!renderHud || !JackpotAnimation.cinematicActive()) return renderHud;
        if (!JackpotAnimation.isPreview() && !(NucleusMod.CONFIG.kcaEnabled
                && NucleusMod.CONFIG.showGameplayHud && NucleusMod.CONFIG.jackpotEnabled)) return true;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return true;
        try {
            JackpotHud.draw(gfx, client, gfx.guiWidth(), gfx.guiHeight());
            return false;
        } catch (RuntimeException ex) {
            NucleusMod.LOGGER.error("Could not draw the KCA reward animation", ex);
            JackpotAnimation.stop();
            return true;
        }
    }
}
