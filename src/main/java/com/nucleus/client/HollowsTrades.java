package com.nucleus.client;

import java.util.Locale;

/** Consumes stripped, lowercase server dialogue. One bit per Keeper per run. */
public final class HollowsTrades {
    public enum Keeper {
        GOLD("Golden Hammer"), DIAMOND("Diamond Axe"), EMERALD("Emerald Hammer"), LAPIS("Lapis Sword");
        public final String tool;
        final String prefix, returned;
        Keeper(String name) {
            tool = "Scavenged " + name;
            prefix = "[npc] keeper of " + name().toLowerCase(Locale.ROOT) + ": ";
            returned = "you have returned the " + tool.toLowerCase(Locale.ROOT);
        }
    }
    private static final Keeper[] KEEPERS = Keeper.values();
    private static final int ALL = (1 << KEEPERS.length) - 1;
    private int returned;

    private static Keeper speaker(String line) {
        if (line.startsWith("[npc] keeper of "))
            for (Keeper k : KEEPERS) if (line.startsWith(k.prefix)) return k;
        return null;
    }

    public static Keeper missing(String line) {
        Keeper k = speaker(line);
        if (k == null) return null;
        int start = k.prefix.length();
        return line.startsWith("take this metal detector",start)
                || line.startsWith("talk to me when you have found",start) ? k : null;
    }

    public static boolean egg(String line) {
        return (line.startsWith("[npc] king yolkar: ") || line.startsWith("[npc] yolkar: "))
                && (line.contains("well done") || line.contains("covering you in my foul stench"));
    }

    public void reset() { returned = 0; }

    public String observe(String line) {
        if (egg(line)) return "yolkar";
        if (returned == ALL) return null;
        Keeper k = speaker(line);
        if (k == null) return null;
        // The final confirmation also covers tools handed in before the timer started.
        if (line.contains("you found all of the items!") && line.contains("jade crystal")) returned = ALL;
        else if (line.contains(k.returned)) returned |= 1 << k.ordinal();
        return returned == ALL ? "tool" : null;
    }
}
