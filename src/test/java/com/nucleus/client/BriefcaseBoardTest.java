package com.nucleus.client;

import java.util.*;
import com.nucleus.client.JackpotAnimation.DropType;
import static com.nucleus.client.BriefcaseBoard.*;
import static com.nucleus.client.JackpotAnimation.DropType.*;

public final class BriefcaseBoardTest {
    private static void check(boolean ok,String label){
        if(!ok) throw new AssertionError(label);
    }
    public static void run(){
        var random=new Random(122);
        var lines=new HashSet<String>();
        var consoles=new HashSet<String>();
        int[] odds={500,250,125,75,35,15,7};
        var progress=new com.nucleus.BriefcaseStreak();
        var zero=new Random(){@Override public int nextInt(int bound){return 0;}};
        for(int i=1;i<=120;i++){
            progress.nextBundle();
            check(progress.denominator()==odds[Math.min(6,(i-1)/10)],"run "+i);
            check(!progress.roll(true,true,zero) && !progress.roll(false,false,zero),"preview or hit");
        }
        check(progress.roll(true,false,zero) && !progress.roll(true,false,zero),"one chance per bundle");
        check(progress.denominator()==7,"interruption keeps odds");
        progress.landed();
        check(progress.denominator()==500 && !progress.roll(true,false,zero),"reset at last stop");
        for(int i=0;i<21;i++)progress.nextBundle();
        progress.leave();
        check(!progress.roll(true,false,zero) && progress.denominator()==125,"rejoin");
        progress.nextBundle();
        check(progress.roll(true,false,zero),"next eligible miss");
        for(var t:Timing.values()){
            for(int i=0;i<6;i++){
                check(t.locks(Math.nextDown(t.stops[i]))==i && t.locks(t.stops[i])==i+1,"stop boundary");
            }
            check(t.stops[5]<t.release && t.release<1,"unlatch after lock");
        }
        check(Timing.SUSPENSE.durationMs(200,2)==16000 && Timing.SUSPENSE.durationMs(50,.5f)==16000,"fixed suspense");
        check(Timing.NORMAL.durationMs(200,2)==2800 && Timing.NORMAL.durationMs(50,.5f)==44800,"normal settings");
        for(DropType drop:DropType.values()){
            boolean trash=drop==BUNDLE || drop==DIVAN_FRAGMENT;
            boolean rare=drop==QUICK_CLAW || drop==DIVANS_ALLOY || drop==JADE_DYE;
            check(locked(drop,999999)==trash && !locked(drop,1000000),"lock "+drop);
            if(trash){
                var fake=new BriefcaseBoard(drop,true,false,random);
                check(fake.kind==Kind.FAKE && fake.timing==Timing.SUSPENSE && fake.faces[5]==drop && big(fake.faces[0]),"fake");
                for(int i=1;i<5;i++)check(fake.faces[i]==fake.faces[0],"bait mismatch");
            }
            for(int i=0;i<5000;i++){
                var board=new BriefcaseBoard(drop,false,i%2==0,random);
                var f=board.faces;
                StringBuilder s=new StringBuilder();
                for(var d:f)s.append(big(d)?'B':miss(d)?'T':'H');
                String row=s.toString();
                check((board.timing==Timing.SUSPENSE)==rare,"wrong timing");
                int triples=0;
                for(int j=0;j<4;j++)if(f[j]==f[j+1] && f[j]==f[j+2] && !big(f[j]))triples++;
                if(rare){
                    for(var d:f)check(d==drop,"jackpot mismatch");
                }else if(trash){
                    check(board.kind==Kind.MISS && f[5]==drop && triples==0,"ordinary miss");
                    for(char ch:new char[]{'B','H','T'})check(row.chars().filter(c->c==ch).count()==2,"2/2/2");
                }else if(board.kind==Kind.LINE){
                    int start=row.indexOf("HHH");
                    check(start>=0 && f[start]==drop && triples==1 && row.contains("B") && row.contains("T"),row);
                    lines.add(row);
                }else{
                    check(triples==0 && (f[4]==drop || f[5]==drop),"consolation");
                    consoles.add(row);
                }
            }
        }
        check(lines.size()==24 && consoles.equals(Set.of("BBBBHT","BBBBHH","BBBTTH")),"coverage "+consoles);
        System.out.println("PASS: 45,000 briefcase boards, all 24 lines, consolation, fake-out, lock and timing rules");
    }
}
