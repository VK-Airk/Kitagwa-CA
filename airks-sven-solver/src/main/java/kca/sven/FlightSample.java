package kca.sven;

/** Consecutive visible samples only. Accumulate small steps until a heading is measurable. */
final class FlightSample {
    private Object source;
    private int lastTick, lastRiseTick;
    private double launchX, launchZ, lastX, lastY, lastZ;
    // Horizontal displacement in blocks since the visible rise began.
    private double travelX, travelZ;
    private boolean airborne;
    private double rise, riseX, riseZ;
    private boolean jump, settling;
    private int arrivals;
    private int arrivalIndex;
    private int bestIndex;
    private double bestErrorTan, secondErrorTan;
    private static final double MAX_ERROR_TAN = Math.tan(Math.toRadians(30));
    private static final double MIN_LEAD_TAN = Math.tan(Math.toRadians(20));
    // A candidate beyond 60 degrees cannot win or veto a winner.
    private static final double TAN_60 = Math.sqrt(3);
    private static final double MIN_RISE_BLOCKS = .075;
    private static final double MIN_TRAVEL_SQ = .000625; // 0.025 blocks, squared.

    void reset() {
        source = null;
        airborne = jump = settling = false;
        arrivals = 0;
    }
    boolean atEndpoint() { return jump || arrivals == 1; }
    boolean checkingArrival() { return jump || settling; }
    boolean ambiguousArrival(int tick) { return lastTick == tick && arrivals > 1; }

    boolean observe(Object entity, int tick, double x, double y, double z) {
        arrivals = 0;
        if (source != entity || tick != lastTick + 1) {
            source = entity;
            lastX = x;
            lastY = y;
            lastZ = z;
            airborne = false;
            rise = 0;
            lastTick = tick;
            return false;
        }
        lastTick = tick;
        bestIndex = -1;
        bestErrorTan = secondErrorTan = Double.POSITIVE_INFINITY;
        double dy = y-lastY, dx = x-lastX, dz = z-lastZ;
        if (airborne && tick-lastRiseTick > 16) airborne = false;
        if (dy > .005) {
            if (rise == 0) { riseX = lastX; riseZ = lastZ; }
            rise += dy;
        } else rise = 0;
        if (rise >= MIN_RISE_BLOCKS) {
            if (!airborne) {
                launchX = riseX;
                launchZ = riseZ;
            }
            airborne = true;
            lastRiseTick = tick;
        }
        travelX = x-launchX;
        travelZ = z-launchZ;
        jump = dx*dx + dz*dz >= 4;
        double travelSq = travelX*travelX + travelZ*travelZ;
        settling = travelSq >= 1 && (dy < -.025 || (dy <= .01 && dx*dx + dz*dz < MIN_TRAVEL_SQ));
        boolean directional = airborne && (jump || travelSq >= MIN_TRAVEL_SQ);
        lastX = x;
        lastY = y;
        lastZ = z;
        return directional;
    }

    void consider(int index, double dx, double dz) {
        consider(index,dx,dz,0);
    }

    void consider(int index, double dx, double dz, double heightDifference) {
        double distanceSq = dx*dx+dz*dz;
        if (checkingArrival() && Math.abs(heightDifference) <= 2.75 && distanceSq <= (jump ? 1 : .49)) {
            arrivals++;
            arrivalIndex = index;
        }
        if (!jump) {
            // Ignore chiefs still stacked at the launch point.
            if (distanceSq <= .16 || distanceSq > 324
                    || (dx+travelX)*(dx+travelX) + (dz+travelZ)*(dz+travelZ) < 2.25) return;
            // Compare the observed heading to each actual spawn bearing.
            double dot = dx*travelX + dz*travelZ;
            if (dot <= 0) return;
            double cross = Math.abs(dx*travelZ - dz*travelX);
            if (cross > TAN_60*dot) return;
            double error = cross/dot;
            if (error < bestErrorTan) {
                secondErrorTan = bestErrorTan;
                bestErrorTan = error;
                bestIndex = index;
            } else if (error < secondErrorTan) secondErrorTan = error;
        }
    }

    int destination() {
        if (jump || arrivals > 0) return arrivals == 1 ? arrivalIndex : -1;
        // tan(second - best) >= tan(20 degrees), with both angles below 60.
        if (bestErrorTan > MAX_ERROR_TAN) return -1;
        return Double.isInfinite(secondErrorTan) || secondErrorTan-bestErrorTan >= MIN_LEAD_TAN*(1+bestErrorTan*secondErrorTan)
            ? bestIndex : -1;
    }
}
