package dev.purplepad;

import java.util.regex.Pattern;

/** Times are monotonic milliseconds. A right click alone can never grant a buff. */
final class RagCast {
    enum Signal { NONE, CHARGING, ACTIVE, CANCELLED }
    private static final Pattern CAST = Pattern.compile("\\bCASTING\\b(?:[\\s\\u00a0]+IN\\b)?");
    private static final Pattern FORMAT = Pattern.compile("§.");
    private long start, blockUntil = Long.MIN_VALUE;
    private boolean pending, sawCharge;
    private int gain;

    static Signal parse(String text) {
        if (text.contains("CANCELLED") || text.contains("CANCELED")) return Signal.CANCELLED;
        if (!text.contains("CASTING")) return Signal.NONE;
        var match = CAST.matcher(text.indexOf('§')<0 ? text : FORMAT.matcher(text).replaceAll(""));
        if (!match.find()) return Signal.NONE;
        return match.end()-match.start()>7 ? Signal.CHARGING : Signal.ACTIVE;
    }

    boolean start(long now, int bonus, boolean fromBar) {
        if(now<blockUntil) return false;
        if(!pending || now-start>=5000) {
            start=now;
            gain=bonus;
            sawCharge=fromBar;
            pending=true;
            return true;
        }
        if(fromBar && !sawCharge) {
            sawCharge=true;
            return true;
        }
        return false;
    }

    boolean pending() { return pending; }
    boolean charging() { return sawCharge && pending; }
    int gain() { return gain; }
    boolean expired(long now) { return pending && now-start>=5000; }
    int chargeTicks(long now) {
        return pending ? Math.clamp((3000-(now-start)+49)/50,0,60) : 0;
    }

    boolean confirm(long now, boolean holding, boolean strict) {
        if(now<blockUntil || (!holding && !(charging() && !expired(now)))) return false;
        // A changed sound pitch is only accepted during the server-confirmed release window.
        if(!strict && (!charging() || now-start<2400 || now-start>4500)) return false;
        pending=false;
        blockUntil=now+12000;
        return true;
    }

    void cancel(long now) {
        pending=false;
        blockUntil=now+1000;
    }

    void reset() {
        pending=false;
        blockUntil=Long.MIN_VALUE;
    }
}
