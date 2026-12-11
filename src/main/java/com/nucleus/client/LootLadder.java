package com.nucleus.client;


import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import static com.nucleus.client.JackpotAnimation.DropType.*;

/** A clipped strip of prizes driven by the legacy wheel's spring at the final boundary. */
final class LootLadder {
    private static final List<JackpotAnimation.DropType> ITEMS = List.of(
        BUNDLE, DIVAN_FRAGMENT, PRECIOUS_PEARL, JADERALD, GEMSTONE_MIXTURE, FLAWLESS_GEMSTONE,
        QUICK_CLAW, DIVANS_ALLOY);
    static final int[] BEATS={0,1450,3270,5500,8300,11800};
    static final int DURATION = BEATS[BEATS.length-1];
    static final float BASE_SPEED = 1.10f;
    private static final int DRAG_MS = 620;
    private static JackpotAnimation.DropType reward;
    private static int last;
    private static final double[] arrivals=new double[ITEMS.size()];
    private static boolean catchWinner;
    private static int edgeLength;
    private static double edgeStart;
    private static boolean alloyBluff;
    private static EdgeFinale edge;

    static void prepare(JackpotAnimation.DropType actual,boolean nearMiss,Random random) {
        reward=actual;
        alloyBluff=nearMiss && actual!=DIVANS_ALLOY && !CrystalVaultHud.dyeEnding() && random.nextInt(1000)==0;
        var top = alloyBluff ? DIVANS_ALLOY : actual;
        if (top == JADE_DYE) top = CrystalVaultHud.dyeEnding() ? QUICK_CLAW : DIVANS_ALLOY;
        last = ITEMS.indexOf(top);
        catchWinner=nearMiss && !alloyBluff && (actual==QUICK_CLAW || actual==DIVANS_ALLOY);
        edgeLength=nearMiss ? random.nextInt(1800,3001) : 0;
        edge=nearMiss ? EdgeFinale.plan(catchWinner,catchWinner,0,EdgeFinale.PARK_MARGIN,1,random,1) : null;
    }

    private static int stage(double clock) {
        int index=0;
        while(index<last && clock>=stageBeat(index+1)) index++;
        return index;
    }

    // These are the same threshold times used for the coin count, title, and score.
    static void sync(double[] ends,int breaks) {
        // With no tease, the last move onto the actual drop ends on the payout downbeat.
        // A losing near miss needs the actual prize in position before the last tug.
        boolean landOnBeat=last>0 && (catchWinner || edge==null);
        int timedRungs=landOnBeat ? last-1 : last;
        int anchors = Math.min(timedRungs, breaks);
        System.arraycopy(ends, 0, arrivals, 1, anchors);
        int lastAccent = BEATS[BEATS.length-2];
        if (anchors < timedRungs && lastAccent-arrivals[anchors] >= DRAG_MS*1.5) {
            // Lower price tiers can stop changing titles early. Use the last musical
            // accent too, leaving room for the new prizes and the final spring motion.
            arrivals[++anchors] = lastAccent;
        }
        // Split the longest musical intervals first so every extra prize gets a
        // readable hold without delaying the final beat or front-loading the climb.
        while (anchors < timedRungs) {
            int widest = 1;
            for (int i=2; i<=anchors; i++) {
                if (arrivals[i]-arrivals[i-1] > arrivals[widest]-arrivals[widest-1]) widest=i;
            }
            double midpoint = (arrivals[widest-1]+arrivals[widest])*.5;
            System.arraycopy(arrivals,widest,arrivals,widest+1,anchors-widest+1);
            arrivals[widest]=midpoint;
            anchors++;
        }
        if(landOnBeat)arrivals[last]=DURATION;
        edgeStart=Math.max(DURATION-edgeLength,arrivals[timedRungs]+350);
    }

    static int rungCount(){return last;}
    static double stageBeat(int index){return arrivals[index];}

    // The screen, prize strip and wheel pressure share one scripted clock.
    private static double edgeTime(double clock) {
        double phase = Math.clamp((clock - edgeStart) / (DURATION - edgeStart), 0, 1);
        if (phase < .20) return phase / .20 - 1;
        if (phase < .77) return (phase - .20) / .57 * edge.resolveAt;
        return edge.resolveAt + (phase - .77) / .23 * (edge.resolveEnd - edge.resolveAt);
    }

    private static double edgeShift(double time) {
        if (time < 0) return .32 * JackpotAnimation.turnProgress(time + 1);
        double margin = edge.margin(time);
        double peakMargin = edge.margin(edge.resolveAt);
        double peak = .32 + .34 * (1 - peakMargin / edge.m0);
        if (time < edge.resolveAt) return .32 + .34 * (1 - margin / edge.m0);
        double endMargin = edge.flip ? -EdgeFinale.FLIP_PAST : edge.m0;
        double resolve = Math.clamp((margin - peakMargin) / (endMargin - peakMargin), 0, 1);
        return peak + ((edge.flip ? 1 : 0) - peak) * resolve;
    }

    static double strain(double clock) {
        if (edge == null || clock <= edgeStart || clock >= DURATION) return 0;
        double time = edgeTime(clock);
        if (time < 0) return 0;
        if (time < edge.resolveAt) return edge.closeness(time);
        double release = (time - edge.resolveAt) / (edge.resolveEnd - edge.resolveAt);
        return edge.closeness(edge.resolveAt - .001) * (1 - JackpotAnimation.turnProgress(release));
    }

    private static JackpotAnimation.DropType faceAt(int index) {
        if(index==last && !alloyBluff && !(reward==JADE_DYE && CrystalVaultHud.dyeEnding()))return reward;
        return ITEMS.get(index);
    }

    static void draw(GuiGraphicsExtractor g,int x,int y,int half,double clock) {
        int index=stage(clock);
        var face=faceAt(index);
        if(edge!=null && clock>=edgeStart && clock<DURATION && !alloyBluff){
            boolean winningBoundary=catchWinner && index==last-1;
            if(winningBoundary || (index==last && last<ITEMS.size()-1)){
                var next=winningBoundary ? reward : ITEMS.get(last+1);
                JackpotAnimation.drawPrizeStrip(g,face,next,x,y,half,edgeShift(edgeTime(clock)));
                return;
            }
        }
        boolean nextRung=index<last;
        if(nextRung || alloyBluff){
            double beat=nextRung ? stageBeat(index+1) : DURATION;
            double travel=1+(clock-beat)/DRAG_MS;
            if(travel>=0 && travel<1){
                JackpotAnimation.drawPrizeStrip(g,face,nextRung ? faceAt(index+1) : reward,
                    x,y,half,JackpotAnimation.turnProgress(travel));
                return;
            }
        }
        JackpotAnimation.drawFace(g,face,x,y,half);
    }

    static void sound(Minecraft client,double previous,double now) {
        if(now>=WinRollup.landAt())return;
        int to=stage(now);
        if(stage(previous)!=to){
            var pack=NucleusSoundPack.current();
            JackpotAnimation.playJackpot(client,pack.click(),.48f*pack.clickGain(),(1f+.10f*to)*pack.clickPitch());
        }
    }
}
