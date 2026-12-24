package com.nucleus.client;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** One capture, fed only by live system chat. A count and its name form one pickup. */
public final class RouteLearner {
    public static final List<String> DEFAULT_ORDER = List.of(
        "yolkar", "amber", "sapphire", "tool", "jade", "amethyst", "topaz");
    private static final Pattern COUNT = Pattern.compile("^[^a-z0-9]*crystal found!?\\s*\\(([1-5])\\s*/\\s*5\\)\\s*$");
    private static final Pattern NAME = Pattern.compile("^(amber|sapphire|jade|amethyst|topaz) crystal!?$");
    private final List<String> seen = new ArrayList<>(7);
    private int count, pending;
    private long deadline;

    public int count() { return count; }
    public void restart() {
        seen.clear();
        count = pending = 0;
    }
    // Also used by normal timed splits.
    static String task(String line) {
        if (ChatLines.isNpc(line) && line.contains("yolkar") &&
                (line.contains("well done") || line.contains("covering you in my foul stench"))) return "yolkar";
        if (line.contains("you have returned the scavenged")) return "tool";
        return null;
    }
    public String observe(String line, long now) {
        line = line.strip();
        if (ChatLines.isPlayerChat(line) || count == 5) return null;
        String task = task(line);
        if (task != null) {
            if (seen.contains(task)) return null;
            seen.add(task);
            return task;
        }
        if (line.contains("crystal found")) {
            var match = COUNT.matcher(line);
            if (match.matches()) {
                int next = match.group(1).charAt(0) - '0';
                if (next == 1 && count > 0 && (count > 1 || now > deadline)) restart();
                pending = next == count + 1 ? next : 0;
                deadline = now + 2000;
            }
            return null;
        }
        if (pending == 0 || now > deadline) return null;
        var name = NAME.matcher(line);
        if (!name.matches()) return null;
        String id = name.group(1);
        pending = 0;
        if (seen.contains(id)) return null;
        count++;
        seen.add(id);
        return id;
    }
    public List<String> result() {
        if (count != 5) return null;
        var route = new ArrayList<>(seen);
        // Pre-completed trades produce no chat. Keep their checkpoints by their crystals.
        if (!route.contains("tool")) route.add(route.indexOf("jade"), "tool");
        if (!route.contains("yolkar")) route.add(route.indexOf("amber"), "yolkar");
        return List.copyOf(route);
    }
}
