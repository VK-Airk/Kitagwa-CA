package kca.sven;

public class MergeWindowTest {
    public static void main(String[] args) {
        assert MergeWindow.phase("Packmaster Soul 58.6M/60M❤") == 1;
        assert MergeWindow.phase("Packmaster Soul 39.6M/60M❤") == 2;
        assert MergeWindow.phase("20,000,000/60M❤") == 2;
        assert MergeWindow.phase("19.8M/60M") == 3;
        assert MergeWindow.phase("39.7M/60M") == 1;
        assert MergeWindow.phase("0/60M") == 3;
        assert MergeWindow.phase("Warrior Wolf") == 0;
        assert MergeWindow.draw(1,true,0);
        assert MergeWindow.draw(2,true,160);
        assert !MergeWindow.draw(2,false,1);
        assert !MergeWindow.draw(2,true,301);
        assert !MergeWindow.draw(3,true,0);
        var overlapping = java.util.List.of("Wolf","Ranger Wolf","Redstone","Warrior Wolf");
        assert "Redstone".equals(MergeWindow.unique(overlapping.stream().filter("Redstone"::equals).toList()));
        assert MergeWindow.unique(java.util.List.of("Redstone A","Redstone B")) == null;
        assert MergeWindow.direction(0,8,0).equals("FRONT");
        assert MergeWindow.direction(0,-8,0).equals("BACK");
        assert MergeWindow.direction(8,0,0).equals("LEFT");
        assert MergeWindow.direction(-8,0,0).equals("RIGHT");
        assert MergeWindow.direction(-8,0,90).equals("FRONT");
        assert MergeWindow.direction(-8,0,-90).equals("BACK");
        assert MergeWindow.inFlightLane(.3,.02,6,.5);
        assert !MergeWindow.inFlightLane(.3,.02,-6,0);
        assert !MergeWindow.inFlightLane(.3,.02,0,6);
        assert !MergeWindow.inFlightLane(0,0,6,0);
        assert !MergeWindow.inFlightLane(4,0,6,0);
        FlightSample flight = new FlightSample();
        Object marker = new Object();
        assert !flight.observe(marker,1,0,70,0);
        assert !flight.observe(marker,2,0,71,0);
        assert flight.observe(marker,3,.06,71,0);
        flight.consider(0,0,8);
        flight.consider(1,7.94,0);
        flight.consider(2,-8,0);
        assert flight.destination() == 1;
        assert flight.observe(marker,4,8,70,0);
        flight.consider(0,6,0);
        assert flight.destination() == -1;
        flight.consider(1,.1,.1);
        assert flight.destination() == 1;
        flight.consider(2,.2,.2);
        assert flight.destination() == -1;
        assert !flight.observe(marker,8,16,70,0);
        assert !flight.observe(new Object(),9,24,70,0);
        System.out.println("Early heading, teleport endpoint and discontinuity checks passed.");
        TurnCue cue = new TurnCue();
        cue.enter(1);
        cue.show(10,0,-8,0,0,0,false);
        for (int tick=10; tick<50; tick++) {
            cue.show(tick,0,-8,0,0,180,false);
            for (int frame=0; frame<6; frame++) assert "BACK".equals(cue.visible(tick));
        }
        assert cue.visible(50)==null && !cue.waiting();
        cue.enter(2);
        assert cue.waiting();
        cue.show(55,8,0,0,0,0,true);
        assert "LEFT".equals(cue.visible(55));
        cue.enter(3);
        assert cue.visible(56)==null && !cue.waiting();
        cue.reset();
        cue.enter(1);
        assert cue.waiting();
        cue.show(100,18,6,10,6,0,true);
        cue.landed(110,10,0);
        assert "BACK".equals(cue.visible(139)) && !cue.estimate;
        assert cue.visible(140)==null;
        System.out.println("Frozen callout, 40-tick expiry and phase reset passed.");
        System.out.println("Direction and flight lane checks passed.");
        System.out.println("Phase and marker lifetime checks passed.");
        testRegions(32, 15);
        testRegions(40, 35);
        FlightSample tie = new FlightSample();
        tie.observe(marker, 1, 0, 70, 0);
        assert tie.observe(marker, 2, .2, 70.4, 0);
        tie.consider(0, 8, 2);
        tie.consider(1, 8, -2);
        assert tie.destination() == -1;
        // A candidate outside the winning cone can still block an ambiguous call.
        assert headingChoice(29,48) == -1;
        assert headingChoice(29,50) == 0;
        assert headingChoice(41,120) == -1;
        assert headingChoice(29,160) == 0;
        testLiftoff();
        testSpawnLayouts();
        var crowd = java.util.List.of("Soul","Pack Spirit");
        assert MergeWindow.body(crowd,null) == null;
        assert MergeWindow.body(crowd,"Soul").equals("Soul");
        assert MergeWindow.body(crowd,"Warrior") == null;
        assert !MergeWindow.aligned(.6,0,0) && !MergeWindow.aligned(0,1,0);
        assert MergeWindow.aligned(.1,.15,.1);
    }

    private static void testSpawnLayouts() {
        var sample = new FlightSample();
        Object soul = new Object();
        for (double radius : new double[]{8, 2, 1.6}) {
            for (int target=0; target<4; target++) {
                sample.reset();
                double bearing = Math.toRadians(17 + target*90);
                double cx = Math.cos(bearing), cz = Math.sin(bearing);
                sample.observe(soul,0,0,70,0);
                assert sample.observe(soul,1,.1*cx,70.2,.1*cz);
                for (int chief=0; chief<4; chief++) {
                    double r = chief == target ? radius : 8;
                    double a = Math.toRadians(17 + chief*90);
                    sample.consider(chief,r*Math.cos(a)-.1*cx,r*Math.sin(a)-.1*cz);
                }
                assert sample.destination() == target;
            }
        }
        // First heads east, then lands gradually on the northern chief.
        sample.reset();
        sample.observe(soul,0,0,70,0);
        assert sample.observe(soul,1,.1,70.2,0);
        sample.consider(0,6.9,0);
        sample.consider(1,-.1,4);
        assert sample.destination() == 0 && !sample.atEndpoint();
        for (int tick=2; tick<=5; tick++)
            assert sample.observe(soul,tick,0,71-.1*tick,tick-1);
        sample.consider(0,7,-4,0);
        sample.consider(1,0,0,0);
        sample.consider(2,.1,0,4); // Another level above the landing.
        assert sample.destination() == 1 && sample.atEndpoint();
        sample.consider(3,.2,0,0);
        assert sample.destination() == -1 && sample.ambiguousArrival(5);
        System.out.println("Rotated and shortened spawns, smooth correction, stacked and ambiguous arrivals passed.");
    }

    private static void testLiftoff() {
        FlightSample sample = new FlightSample();
        Object soul = new Object();
        sample.observe(soul, 0, 0, 70, 0);
        assert !sample.observe(soul, 1, 3, 70, 0);
        assert !sample.observe(soul, 2, 3.1, 69.75, 0);
        assert !sample.observe(soul, 3, 3.2, 69.75, 0);
        assert !sample.observe(soul, 4, 3.2, 70, 0);
        assert sample.observe(soul, 5, 3.23, 70.1, 0);
        sample.consider(0, .5, 0);
        assert sample.destination() == -1;
        sample.consider(1, 7, .8);
        assert sample.destination() == 1;
        sample.reset();
        sample.observe(soul, 0, 0, 70, 0);
        assert !sample.observe(soul, 1, .015, 70.04, 0);
        assert sample.observe(soul, 2, .03, 70.08, 0);
        for (int tick=3; tick<22; tick++) sample.observe(soul,tick,.03,70.08,0);
        assert !sample.observe(soul,22,3,70.08,0);
        assert !sample.observe(soul,24,7,70.4,0);
    }

    private static int headingChoice(double first, double second) {
        Object marker = new Object();
        FlightSample sample = new FlightSample();
        sample.observe(marker,1,0,70,0);
        assert sample.observe(marker,2,.2,70.4,0);
        sample.consider(0,8*Math.cos(Math.toRadians(first)),8*Math.sin(Math.toRadians(first)));
        sample.consider(1,8*Math.cos(Math.toRadians(second)),8*Math.sin(Math.toRadians(second)));
        return sample.destination();
    }

    /** Seeded, labeled geometry. The intended wolf is chosen before adding heading error. */
    private static void testRegions(int regionSpread, int headingNoise) {
        var rng = new java.util.Random(41403);
        int right = 0, wrong = 0, withheld = 0;
        int trials = 20000;
        var sample = new FlightSample();
        Object marker = new Object();
        double[] x = new double[4], z = new double[4];
        for (int trial = 0; trial < trials; trial++) {
            // The launch position can be offset from the center of the four spawn regions.
            double startX = rng.nextDouble(-1.5,1.5), startZ = rng.nextDouble(-1.5,1.5);
            for (int i = 0; i < 4; i++) {
                double angle = Math.toRadians(i*90 + rng.nextDouble(-regionSpread,regionSpread));
                double radius = rng.nextDouble(6,14);
                x[i] = radius*Math.cos(angle);
                z[i] = radius*Math.sin(angle);
            }
            int target = rng.nextInt(4);
            double heading = Math.atan2(z[target]-startZ,x[target]-startX)
                + Math.toRadians(rng.nextDouble(-headingNoise,headingNoise));
            double move = rng.nextDouble(.06,.35);
            double endX = startX + move*Math.cos(heading), endZ = startZ + move*Math.sin(heading);
            sample.reset();
            sample.observe(marker,1,startX,70,startZ);
            assert sample.observe(marker,2,endX,70.4,endZ);
            for (int i=0; i<4; i++) sample.consider(i,x[i]-endX,z[i]-endZ);
            int pick = sample.destination();
            if (pick < 0) withheld++;
            else if (pick == target) right++;
            else wrong++;
        }
        assert right + wrong + withheld == trials && right > trials*.7;
        assert withheld > 0 && (headingNoise > 15 || wrong < trials*.01);
        System.out.printf("Spread +/-%d, heading error +/-%d: correct %d, wrong %d, withheld %d of %d%n",
            regionSpread, headingNoise, right, wrong, withheld, trials);
    }
}
