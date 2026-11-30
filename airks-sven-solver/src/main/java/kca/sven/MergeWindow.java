package kca.sven;

import java.util.regex.Pattern;

/** The alpha footage shows possession in the upper two health thirds. */
final class MergeWindow {
    private static final Pattern HEALTH = Pattern.compile("([\\d,.]+)\\s*([kmb]?)\\s*/\\s*([\\d,.]+)\\s*([kmb]?)", Pattern.CASE_INSENSITIVE);

    static int phase(String label) {
        var m = HEALTH.matcher(label);
        if (!m.find()) return 0;
        try {
            double hp = amount(m.group(1), m.group(2)), max = amount(m.group(3), m.group(4));
            if (!(max > 0 && hp >= 0 && hp <= max)) return 0;
            if (hp * 100 <= max * 33) return 3;
            return hp * 100 <= max * 66 ? 2 : 1;
        } catch (NumberFormatException malformed) { return 0; }
    }

    private static double amount(String number, String unit) {
        double factor = switch (unit.toUpperCase(java.util.Locale.ROOT)) {
            case "K" -> 1e3;
            case "M" -> 1e6;
            case "B" -> 1e9;
            default -> 1;
        };
        return Double.parseDouble(number.replace(",", "")) * factor;
    }

    static <T> T unique(java.util.List<T> visibleMarkers) {
        return visibleMarkers.size() == 1 ? visibleMarkers.getFirst() : null;
    }

    static <T> T body(java.util.List<T> visible, T previousForCue) {
        if (visible.size() == 1) return visible.getFirst();
        return previousForCue != null && visible.contains(previousForCue) ? previousForCue : null;
    }

    static boolean aligned(double dx, double dy, double dz) {
        return dx*dx+dz*dz <= .16 && Math.abs(dy) <= .65;
    }

    static String direction(double dx, double dz, float yaw) {
        double angle = Math.toRadians(yaw);
        double front = dz*Math.cos(angle) - dx*Math.sin(angle);
        double right = -dx*Math.cos(angle) - dz*Math.sin(angle);
        if (Math.abs(front) >= Math.abs(right)) return front >= 0 ? "FRONT" : "BACK";
        return right >= 0 ? "RIGHT" : "LEFT";
    }

    static boolean inFlightLane(double vx, double vz, double dx, double dz) {
        double speedSq = vx*vx + vz*vz, distSq = dx*dx + dz*dz;
        double dot = vx*dx + vz*dz;
        // Within eighteen degrees of observed flight, still ahead of the marker.
        return speedSq >= .012 && speedSq < 4 && distSq > 1 && distSq <= 196
            && dot > 0 && dot*dot > .905*speedSq*distSq;
    }

    static boolean draw(int phase, boolean visibleMarker, int ticksSinceSoul) {
        return (phase == 1 || phase == 2) && visibleMarker && ticksSinceSoul <= 300;
    }
}
