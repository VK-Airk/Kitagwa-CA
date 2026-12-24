package com.nucleus.client;

import com.nucleus.client.JackpotAnimation.DropType;
import java.util.random.RandomGenerator;
import static com.nucleus.client.JackpotAnimation.DropType.*;

/** Cosmetic reel choices only. The caller owns the actual reward and its value. */
final class BriefcaseBoard {
    private static final DropType[] BIG = {DIVANS_ALLOY, QUICK_CLAW, JADE_DYE};
    private static final DropType[] HIT = {GEMSTONE_MIXTURE, JADERALD, PRECIOUS_PEARL, FLAWLESS_GEMSTONE};
    enum Kind { JACKPOT, FAKE, FOUR, THREE, LINE, MISS }
    enum Timing {
        NORMAL(11200,500,1360,2750,4700,7300,9900),
        SUSPENSE(16000,500,1500,3200,5800,9600,14600);

        final int duration, lastStop;
        final float[] stops = new float[6];
        final float[] turns = new float[6];
        final float release;

        Timing(int ms, int... times) {
            duration=ms;
            lastStop=times[5];
            for(int i=0;i<6;i++){
                stops[i]=times[i]/(float)ms;
                turns[i]=3+times[i]/240f;
            }
            release=(lastStop+240)/(float)ms;
        }
        long durationMs(int reelSpeed,float wheelSpeed){
            return this==SUSPENSE ? duration : (long)(duration*100.0/Math.clamp(reelSpeed,50,200)/wheelSpeed);
        }
        int locks(float progress){
            int n=0;
            while(n<6 && progress>=stops[n]) n++;
            return n;
        }
    }

    static boolean big(DropType t){return t==DIVANS_ALLOY || t==QUICK_CLAW || t==JADE_DYE;}
    static boolean miss(DropType t){return t==BUNDLE || t==DIVAN_FRAGMENT;}
    static boolean locked(DropType t,long coins){return miss(t) && coins<1_000_000L;}

    final DropType[] faces=new DropType[6];
    final Kind kind;
    final Timing timing;

    BriefcaseBoard(DropType reward,boolean fake,boolean teasePair,RandomGenerator random){
        if(big(reward)){
            kind=Kind.JACKPOT;
            java.util.Arrays.fill(faces,reward);
        }else if(miss(reward)){
            if(fake){
                kind=Kind.FAKE;
                java.util.Arrays.fill(faces,0,5,pick(BIG,random));
                faces[5]=reward;
            }else{
                kind=Kind.MISS;
                // Two of each category. No triple, even if we deliberately pair a rare icon.
                faces[0]=pick(BIG,random);
                faces[1]=teasePair?faces[0]:other(BIG,faces[0],random);
                faces[2]=pick(HIT,random);
                faces[3]=other(HIT,faces[2],random);
                faces[4]=reward==BUNDLE?DIVAN_FRAGMENT:BUNDLE;
                faces[5]=reward;
                for(int i=4;i>0;i--){
                    int j=random.nextInt(i+1);
                    var tmp=faces[j];faces[j]=faces[i];faces[i]=tmp;
                }
            }
        }else{
            // A consolation replaces one in twelve ordinary lines. The jackpot requires six.
            int variant=random.nextInt(36);
            if(variant<3){
                kind=variant==2?Kind.THREE:Kind.FOUR;
                // BBBBHT / BBBBHH offer a late consolation, BBBTTH lands it on reel six.
                int count=kind==Kind.THREE?3:4;
                java.util.Arrays.fill(faces,0,count,pick(BIG,random));
                if(count==3)faces[3]=trash(random);
                faces[4]=count==3?trash(random):reward;
                faces[5]=variant==0?trash(random):reward;
            }else{
                kind=Kind.LINE;
                // Four starting positions x six arrangements of BBT/BTT.
                int start=random.nextInt(4), single=random.nextInt(3), filler=0;
                boolean twoBig=random.nextBoolean();
                for(int i=0;i<6;i++){
                    if(i>=start && i<start+3) faces[i]=reward;
                    else faces[i]=((filler++!=single)==twoBig)?pick(BIG,random):trash(random);
                }
            }
        }
        timing=kind==Kind.JACKPOT || kind==Kind.FAKE ? Timing.SUSPENSE : Timing.NORMAL;
    }

    private static DropType trash(RandomGenerator r){return r.nextBoolean()?BUNDLE:DIVAN_FRAGMENT;}
    private static DropType pick(DropType[] pool, RandomGenerator r){return pool[r.nextInt(pool.length)];}
    private static DropType other(DropType[] pool,DropType excluded,RandomGenerator r){
        DropType candidate=pool[r.nextInt(pool.length-1)];
        return candidate==excluded?pool[pool.length-1]:candidate;
    }
}
