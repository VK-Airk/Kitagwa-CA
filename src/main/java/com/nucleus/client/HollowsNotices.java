package com.nucleus.client;

import com.nucleus.NucleusConfig.NoticeMode;
import com.nucleus.NucleusMod;
import dev.purplepad.MessageDraft;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.Locale;

public final class HollowsNotices {
    public static final String SPAWN = "&6Bal &fis spawning! &7({coords})";
    public static final String ARRIVAL = "&fArrived at &6Bal &7({coords})";
    public static final String MISSING = "&cMissing &e{tool} &7· Keeper of {keeper}";
    public static final String EGG = "&6King Yolkar &aaccepted your Goblin Egg!";
    private static final long[] last = new long[HollowsTrades.Keeper.values().length + 1];
    private static long until;
    static String headline, detail;
    static boolean success;

    static void reset() {
        until = 0;
        java.util.Arrays.fill(last,0);
    }
    static boolean active() { return until != 0 && System.currentTimeMillis() < until; }

    static void dialogue(String raw,long now) {
        if (!raw.contains("[NPC]")) return;
        String line = HollowsDetector.stripFormatting(raw).strip().toLowerCase(Locale.ROOT);
        var keeper = HollowsTrades.missing(line);
        boolean egg = keeper == null && HollowsTrades.egg(line);
        if (!egg && keeper == null) return;
        var cfg = NucleusMod.CONFIG;
        NoticeMode mode = egg ? cfg.eggNotice : cfg.keeperNotice;
        int key = egg ? 0 : keeper.ordinal()+1;
        if (mode == NoticeMode.OFF || now-last[key] < (egg ? 6000 : 2500)) return;
        last[key] = now;
        if (mode != NoticeMode.CHAT) {
            success = egg;
            headline = egg ? "Egg accepted!" : "Missing tool!";
            detail = egg ? "King Yolkar" : keeper.tool;
            until = now + 2500;
        }
        if (mode != NoticeMode.HUD)
            chat(egg ? EGG : MISSING, egg ? cfg.eggText : cfg.missingToolText, keeper);
    }

    public static String format(String fallback,String draft,HollowsTrades.Keeper keeper,String player,String coords) {
        String text = MessageDraft.colors(draft == null || draft.isBlank() ? fallback : draft.strip())
                .replace("{player}",player).replace("{coords}",coords);
        if (keeper == null) return text;
        String name = keeper.name();
        return text.replace("{tool}",keeper.tool).replace("{keeper}",name.charAt(0)+name.substring(1).toLowerCase(Locale.ROOT));
    }

    static void chat(String fallback,String draft,HollowsTrades.Keeper keeper) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !KcaChat.allowed()) return;
        var p = mc.player.blockPosition();
        String text = format(fallback,draft,keeper,mc.player.getGameProfile().name(),p.getX()+" "+p.getY()+" "+p.getZ());
        KcaChat.chat(mc,Component.literal(KcaChat.PREFIX+text));
    }
}
