package com.nucleus.client;

import com.nucleus.NucleusMod;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import static com.nucleus.client.JackpotAnimation.DropType.*;

/** One item at a time. The last two holds use the legacy wheel's creep, rollback and shiver. */
final class LootLadder {
    private static final JackpotAnimation.DropType[] ITEMS={BUNDLE,DIVAN_FRAGMENT,JADERALD,QUICK_CLAW,DIVANS_ALLOY};
    static final int[] BEATS={0,1450,3270,5500,8300,11800};
    static final int DURATION = BEATS[BEATS.length-1];
    private static final EdgeFinale[] ROCKS = new EdgeFinale[ITEMS.length];

    

    static void prepare(long seed) {
        Random random = new Random(seed);
        ROCKS[4]=EdgeFinale.plan(false,false,0,4,1,random);
    }

    private static double beatClock(double clock) {
        return DURATION*Math.clamp(clock/Math.max(1,WinRollup.landAt()),0,1);
    }

    private static int stage(double beat) {
        int index=0;
        while(index+1<ITEMS.length && beat>=BEATS[index+1])index++;
        return index;
    }

    private static double progress(double beat,int index) {
        return (beat-BEATS[index])/(BEATS[index+1]-BEATS[index]);
    }

    static void draw(GuiGraphicsExtractor g,int x,int y,int half,double clock) {
        double beat=beatClock(clock);
        int index=stage(beat);
        double p=progress(beat,index);
        double strain=0;
        if(NucleusMod.CONFIG.nearMiss && index==4 && ROCKS[index]!=null) {
            EdgeFinale rock=ROCKS[index];
            strain=rock.closeness(Math.min(rock.decisionAt-.01,p*rock.decisionAt));
        }
        double pop=Math.max(0,1-(beat-BEATS[index])/210);
        int lift=(int)Math.round(half*(.18*pop+.12*strain));
        int radius=(int)Math.round(half*(1+.14*pop+.19*strain));
        JackpotAnimation.drawFace(g,ITEMS[index],x,y-lift,radius);
    }

    static void sound(Minecraft client,double previous,double now) {
        if(now>=WinRollup.landAt())return;
        double a=beatClock(previous), b=beatClock(now);
        int from=stage(a), to=stage(b);
        if(from!=to) {
            var pack=NucleusSoundPack.current();
            JackpotAnimation.playJackpot(client,pack.click(),.48f*pack.clickGain(),
                (1f+.10f*to)*pack.clickPitch());
        }
    }
}
