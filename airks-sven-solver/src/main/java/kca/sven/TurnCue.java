package kca.sven;

/** One camera-relative instruction per possession phase. */
final class TurnCue {
    private int lastIssuedPhase, expiresAtTick, phase;
    private String text;
    private double originX, originZ;
    private float initialYaw;
    boolean estimate;

    void reset() {
        lastIssuedPhase = phase = 0;
        text = null;
    }

    void enter(int next) {
        if (phase == next) return;
        if (next == 1 && phase >= 2) lastIssuedPhase = 0;
        phase = next;
        text = null;
    }

    boolean waiting() {
        return phase >= 1 && phase <= 2 && lastIssuedPhase < phase;
    }

    void show(int tick, double x, double z, double playerX, double playerZ, float yaw, boolean likely) {
        double dx = x-playerX, dz = z-playerZ;
        if (!waiting() || dx*dx + dz*dz <= 1) return;
        originX = playerX;
        originZ = playerZ;
        initialYaw = yaw;
        text = MergeWindow.direction(dx,dz,yaw);
        estimate = likely;
        expiresAtTick = tick + 40;
        lastIssuedPhase = phase;
    }

    void landed(int tick, double x, double z) {
        if (phase != 1 || !estimate || visible(tick) == null) return;
        double dx = x-originX, dz = z-originZ;
        if (dx*dx + dz*dz <= 1) { text = null; return; }
        text = MergeWindow.direction(dx,dz,initialYaw);
        estimate = false;
    }

    String visible(int tick) { return tick < expiresAtTick ? text : null; }
}
