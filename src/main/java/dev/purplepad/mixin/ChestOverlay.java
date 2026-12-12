package dev.purplepad.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Use the real layout, including changes made by other inventory mods. */
@Mixin(AbstractContainerScreen.class)
public interface ChestOverlay {
    @Accessor("leftPos") int kca$left();
    @Accessor("topPos") int kca$top();
    @Accessor("imageWidth") int kca$width();
}
