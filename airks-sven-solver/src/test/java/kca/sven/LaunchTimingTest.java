package kca.sven;

import java.util.Random;

/** Compare first-call latency on reproducible, multi-tick visible takeoffs. */
public final class LaunchTimingTest {
    public static void main(String[] args) {
        Random random = new Random(91358);
        FlightSample flight = new FlightSample();
        Object soul = new Object();
        int[] timings = new int[11];
        int correct = 0, wrong = 0;
        for (int trial=0; trial<10000; trial++) {
            double[] x = new double[4], z = new double[4];
            for (int wolf=0; wolf<4; wolf++) {
                double angle = Math.toRadians(90*wolf + random.nextDouble(-35,35));
                double radius = random.nextDouble(6,14);
                x[wolf] = radius*Math.cos(angle);
                z[wolf] = radius*Math.sin(angle);
            }
            int target = random.nextInt(4);
            double px = random.nextDouble(-1,1), pz = random.nextDouble(-1,1);
            double heading = Math.atan2(z[target]-pz,x[target]-px);
            double speed = random.nextDouble(.015,.13), climb = random.nextDouble(.04,.23);
            int picked = -1;
            flight.reset();
            flight.observe(soul,0,px,70,pz);
            for (int tick=1; tick<=10; tick++) {
                double angle = heading + Math.toRadians(random.nextDouble(-30,30));
                px += speed*Math.cos(angle);
                pz += speed*Math.sin(angle);
                if (!flight.observe(soul,tick,px,70+climb*tick,pz) || picked >= 0) continue;
                for (int wolf=0; wolf<4; wolf++) flight.consider(wolf,x[wolf]-px,z[wolf]-pz);
                picked = flight.destination();
                if (picked >= 0) timings[tick]++;
            }
            if (picked == target) correct++;
            else if (picked >= 0) wrong++;
        }
        System.out.printf("Takeoff simulation: tick 1 %d; by tick 2 %d; correct %d; wrong %d; no call %d%n",
            timings[1],timings[1]+timings[2],correct,wrong,10000-correct-wrong);
        if (args.length == 0) {
            assert timings[1] > 5500;
            assert correct > 9700 && wrong < 250;
        }
    }
}
