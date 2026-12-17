package dev.purplepad;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A native settings destination that doesn't need a second, legacy editor. */
final class SettingsPage extends Screen {
    final int branch;
    private final Screen parent;

    SettingsPage(Screen parent,int branch,String title) {
        super(Component.literal(title));
        this.parent=parent;
        this.branch=branch;
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
