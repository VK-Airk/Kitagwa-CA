package kca.sven;

/** Phase-local state shared by the tick and HUD callbacks. */
final class Possession<T> {
    final FlightSample soulFlight = new FlightSample(), markerFlight = new FlightSample();
    final TurnCue turn = new TurnCue();
    T lockedChief, landingCue, marker;
    boolean confirmed, haveStart;
    int phase;

    boolean enter(int next) {
        if (phase == next) return false;
        phase = next;
        lockedChief = landingCue = null;
        confirmed = haveStart = false;
        if (next != 2) marker = null;
        soulFlight.reset();
        markerFlight.reset();
        turn.enter(next);
        return true;
    }

    void reset() {
        enter(0);
        turn.reset();
    }
}
