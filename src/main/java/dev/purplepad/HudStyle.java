package dev.purplepad;

import com.nucleus.client.HudTint;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public enum HudStyle {
    SIMPLE("Simple"), @com.google.gson.annotations.SerializedName(value="KCA", alternate={"MADO"}) KCA("KCA"), FANCY("Purple Pad Fancy"), DETAILED("Detailed");

    final String label;
    HudStyle(String label) { this.label = label; }

    void applyToAll() throws java.io.IOException {
        if (KcaEdition.DUNGEONS) {
            var timer = PurplePadClient.timerConfig();
            timer.setStyle(this);
            PurplePadClient.applySettings(timer);
            RunStats.setStyle(this);
        }
        var cfg = com.nucleus.NucleusMod.CONFIG;
        cfg.nucleusHudStyle = this;
        if (cfg.chestValue != com.nucleus.NucleusConfig.ChestStyle.Off) cfg.chestValue = switch (this) {
            case SIMPLE -> com.nucleus.NucleusConfig.ChestStyle.Classic;
            case KCA -> com.nucleus.NucleusConfig.ChestStyle.KCA;
            case FANCY -> com.nucleus.NucleusConfig.ChestStyle.Fancy;
            case DETAILED -> com.nucleus.NucleusConfig.ChestStyle.Detailed;
        };
        cfg.save();
    }

    static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h,int edge) {
        if(w<3 || h<3)return;
        int r=Math.min(5,h/4);
        KcaTheme.rounded(g,x+1,y+2,w,h,r,0x650b0710);
        KcaTheme.rounded(g,x,y,w,h,r,edge|0xff000000);
        KcaTheme.rounded(g,x+1,y+1,w-2,h-2,r-1,0xff241c2a);
    }

    public void backdrop(GuiGraphicsExtractor g, int left, int top, int right, int bottom, int accent) {
        if (this == SIMPLE) return;
        if (this == DETAILED) {
            panel(g,left,top,right-left,bottom-top,accent);
            return;
        }
        if (this == KCA) {
            g.fill(left, top, right, bottom, HudTint.bg());
            return;
        }
        g.fill(left + 1, top + 1, right - 1, bottom - 1, 0xE8201620);
        g.fill(left, top, right, top + 1, accent);
        g.fill(left, bottom - 1, right, bottom, accent);
        g.fill(left, top + 1, left + 1, bottom - 1, accent);
        g.fill(right - 1, top + 1, right, bottom - 1, accent);
        int corner = Math.min(4, (right - left) / 2);
        g.fill(left, top + 1, left + corner, top + 2, accent);
        g.fill(right - corner, top + 1, right, top + 2, accent);
        g.fill(left, bottom - 2, left + corner, bottom - 1, accent);
        g.fill(right - corner, bottom - 2, right, bottom - 1, accent);
    }
}
