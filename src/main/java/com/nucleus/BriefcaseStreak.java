package com.nucleus;

import java.util.random.RandomGenerator;

/** Saved with run history. Only the run count survives disconnects. */
public final class BriefcaseStreak {
    private static final int[] ODDS={500,250,125,75,35,15,7};
    private static final int CAP=(ODDS.length-1)*10+1;
    private int runs;
    private transient boolean eligible;

    public boolean nextBundle(){
        eligible=true;
        if(runs>=CAP)return false;
        runs=Math.max(0,runs)+1;
        return true;
    }

    public int denominator(){return ODDS[Math.clamp(runs-1,0,CAP-1)/10];}

    public boolean roll(boolean miss,boolean preview,RandomGenerator random){
        if(preview || !eligible || !miss)return false;
        eligible=false;
        return random.nextInt(denominator())==0;
    }

    public void leave(){eligible=false;}
    public void landed(){runs=0;eligible=false;}
}
