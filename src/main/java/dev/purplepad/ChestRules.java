package dev.purplepad;

import java.util.Locale;
import java.util.regex.Pattern;

final class ChestRules {
    private ChestRules() {}
    enum Kind { STORAGE, REWARD, OTHER }
    private static final Pattern STORAGE = Pattern.compile(
        "(?i)(?:(?:large |trapped |ender )?chest|(?:small |medium |large |greater |jumbo )?backpack)(?: (?:\\(\\d+/\\d+\\)|#\\d+|\\(Slot #\\d+\\)))?");
    private static final Pattern REWARD = Pattern.compile(
        "(?i)(?:wood|gold|diamond|emerald|obsidian|bedrock) chest");
    private static final Pattern COINS = Pattern.compile("(?i)([\\d,]+) coins?");
    static Kind kind(String title) {
        if (REWARD.matcher(title).matches()) return Kind.REWARD;
        return STORAGE.matcher(title).matches() ? Kind.STORAGE : Kind.OTHER;
    }
    // Ender Chest and Backpack pages have a row of navigation controls.
    static int startSlot(String title) {
        String lower=title.toLowerCase(Locale.ROOT);
        return lower.startsWith("ender chest (") || lower.contains("backpack (slot #") ? 9 : 0;
    }
    static long cost(String line) {
        if (line.equalsIgnoreCase("free")) return 0;
        var match = COINS.matcher(line);
        if (!match.matches()) return -1;
        try { return Long.parseLong(match.group(1).replace(",", "")); }
        catch (NumberFormatException ignored) { return -1; }
    }
    // Never claim a profit if any required input is missing.
    static double net(double total, boolean incomplete, long cost, boolean deduct, int percent, int extra) {
        if (incomplete || (deduct && cost < 0)) return Double.NaN;
        return total * (100 - percent) / 100.0 - (deduct ? cost : 0) - extra;
    }
    static String coins(double n) {
        if (Math.abs(n) < 1000) return Long.toString(Math.round(n));
        double divisor = Math.abs(n) >= 1e9 ? 1e9 : Math.abs(n) >= 1e6 ? 1e6 : 1e3;
        return String.format(Locale.ROOT, "%.2f%s", n/divisor, divisor == 1e9 ? "B" : divisor == 1e6 ? "M" : "k");
    }
}
