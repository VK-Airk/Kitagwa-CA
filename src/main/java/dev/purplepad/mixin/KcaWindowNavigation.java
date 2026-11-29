package dev.purplepad.mixin;

import dev.purplepad.KcaWindow;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
abstract class KcaWindowNavigation {
    @ModifyVariable(method="setScreen",at=@At("HEAD"),argsOnly=true)
    private Screen kcaWindow(Screen requested){return KcaWindow.wrap(requested);}
}
