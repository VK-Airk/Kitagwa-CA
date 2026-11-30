package kca.sven;

public final class PhaseAndSearchTest {
    public static void main(String[] args) {
        skipDematerialization(false);
        skipDematerialization(true);
        var fight = new Possession<Object>();
        fight.enter(1);
        Object marker = new Object();
        fight.marker = marker;
        assert fight.enter(2) && fight.marker == marker;
        assert fight.turn.waiting();
        fight.turn.show(80,5,9,0,0,0,false);
        assert fight.enter(3) && !fight.turn.waiting() && fight.turn.visible(81) == null;
        assert fight.marker == null;
        fight.reset();
        assert fight.enter(3) && !fight.turn.waiting();
        testIdleSearch();
        System.out.println("Direct P1 to P3, confirmed and predicted locks, ordinary P2 and fresh P3 acquisition passed.");
    }

    private static void skipDematerialization(boolean confirmed) {
        var state = new Possession<Object>();
        Object soul = new Object(), marker = new Object();
        state.enter(MergeWindow.phase("Packmaster Soul 59.4M/60M"));
        state.lockedChief = new Object();
        state.marker = marker;
        state.landingCue = confirmed ? marker : null;
        state.confirmed = confirmed;
        state.haveStart = true;
        state.soulFlight.observe(soul,9,0,70,0);
        assert state.soulFlight.observe(soul,10,.2,70.3,0);
        state.markerFlight.observe(marker,9,0,70,0);
        assert state.markerFlight.observe(marker,10,3,70.3,0);
        state.turn.show(10,6,0,0,0,0,true);
        assert state.turn.visible(10) != null;
        assert state.enter(MergeWindow.phase("Packmaster Soul 17.9M/60M"));
        assert state.phase == 3 && !MergeWindow.draw(state.phase,true,0);
        assert state.lockedChief == null && state.marker == null && state.landingCue == null;
        assert !state.confirmed && !state.haveStart && !state.turn.waiting() && state.turn.visible(11)==null;
        assert !state.markerFlight.atEndpoint() && !state.markerFlight.observe(marker,11,4,70.5,0);
        assert !state.soulFlight.observe(soul,11,1,70.5,0);
        assert !state.enter(3);
    }

    private static void testIdleSearch() {
        var search = new SoulSearch();
        int count = 0;
        for (int t=1;t<=1200;t++) if (search.due(t)) count++;
        assert count == 107;
        search.announced(1200,"Some other soul spawned");
        assert !search.due(1201);
        search.announced(1201,"SLAYER BOSS! The ☠ Packmaster Soul spawned! (3)");
        for (int t=1202;t<=1220;t++) assert search.due(t);
        search.reset();
        assert search.due(1221);
        System.out.printf("Idle world query schedule over 1200 ticks: previous 300, current %d.%n",count);
    }
}
