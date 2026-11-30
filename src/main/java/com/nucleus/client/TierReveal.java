package com.nucleus.client;

import com.nucleus.NucleusMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

final class TierReveal {
    private static int tugMs=1650;
    static void prepare(java.util.Random random){tugMs=random.nextInt(1250,2251);}
    static final int FALL_MS = 1100;
    private static final Identifier STONE = Identifier.fromNamespaceAndPath("kca","textures/item/mossy_shards.png");
    // Each mask follows an angled fracture in the original mossy shell. Positions are its pivots in texture pixels.
    private record Shard(int x, int y, int beat) {}
    private static final Shard[] SHARDS = {
        new Shard(3,13,0), new Shard(8,22,2), new Shard(8,12,3), new Shard(14,9,2),
        new Shard(21,6,1), new Shard(28,11,0), new Shard(28,18,1), new Shard(21,22,4),
        new Shard(15,19,5), new Shard(18,13,6), new Shard(23,16,4), new Shard(7,26,3)
    };

    static void draw(GuiGraphicsExtractor g,int x,int y,int half,double clock) {
        if(!WinRollup.stoneReveal()) {
            LootLadder.draw(g,x,y,half,clock);
            return;
        }
        double land=WinRollup.landAt();
        boolean deep=NucleusMod.CONFIG.legacyRewardPopup;
        var decoy=JackpotAnimation.decoy;
        double opening=WinRollup.breakTime(deep?4:2);
        float exposure=ease((clock-opening-(deep?500:0))/900);
        float transition=(float)((clock-land)/FALL_MS);
        // Only one model owns the stage. The bait clears the opening before the actual drop emerges.
        if(transition<.40f && decoy!=JackpotAnimation.type()) {
            float drop=ease(transition/.40);
            JackpotAnimation.drawFace(g,decoy,x,y+Math.round(half*.72f*drop),Math.round(half*.58f*exposure*(1-drop)));
        } else {
            float rise=decoy==JackpotAnimation.type()?ease(transition):ease((transition-.40)/.60);
            float radius=decoy==JackpotAnimation.type()?.58f*exposure*(1-rise)+rise:rise;
            JackpotAnimation.drawFace(g,JackpotAnimation.type(),x,y+Math.round(half*.12f*(1-rise)*rise),Math.round(half*radius));
        }
        g.nextStratum();
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(x,y);
            float tilt=deep?(float)(.13+.08*Math.sin(clock*.0007)):0;
            if(deep){pose.rotate(-.07f);pose.scale((float)Math.cos(tilt),.96f);}
            // Draw the sidewalls behind the entire front, so neighbouring masks meet without seams.
            if(deep)for(int depth=3;depth>0;depth--)
                pieces(g,half,clock,land,depth,tilt);
            pieces(g,half,clock,land,0,tilt);
        } finally {pose.popMatrix();}
    }

    private static void pieces(GuiGraphicsExtractor g,int half,double clock,double land,int depth,float tilt) {
        var pose=g.pose();
        for(int i=0;i<SHARDS.length;i++){
            Shard s=SHARDS[i];
            double hit=s.beat==6?land:WinRollup.breakTime(s.beat)+(i%3)*55;
            float fall=(float)Math.clamp((clock-hit)/FALL_MS,0,1);
            if(fall>=1)continue;
            float side=(s.x-16)/16f,px=side*half,py=(s.y-16)*half/16f;
            float dx=half*(side*.91f+.10f)*fall,dy=half*(2.75f*fall*fall-.38f*fall);
            float angle=fall*(side*1.55f+.27f);
            // The last two stone faces hinge away before a solid model emerges between them.
            if(tilt!=0 && s.beat>=5){
                float open=ease((clock-WinRollup.breakTime(4))/700);
                if(s.beat==6)open*=.20f+.80f*fall;
                float direction=s.beat==6?1:-1;
                dx+=half*1.08f*direction*open;
                dy-=half*.09f*open;
                angle+=direction*.52f*open;
            }
            if(s.beat==6 && JackpotAnimation.nearMissEnabled()){
                float t=(float)Math.clamp((clock-hit+tugMs)/tugMs,0,1);
                // Two failed tugs, then sustained tension and a sharp release.
                double tug=t<.32?Math.sin(Math.PI*t/.32)*.38:
                    t<.65?Math.sin(Math.PI*(t-.32)/.33)*.66:ease((t-.65)/.27);
                float pull=(float)tug*(1-fall);
                dx+=half*(.23f*pull+.50f*fall);
                dy-=half*(.13f*pull+.24f*fall);
                angle+=pull*(.32f+.065f*(float)Math.sin(clock*.049));
            }
            float shrink=1-ease((fall-.58)/.42);
            pose.pushMatrix();
            try {
                pose.translate(px+dx-depth*half*(.023f+tilt*.10f),py+dy+depth*half*.017f);
                pose.rotate(angle);
                pose.scale(shrink*(depth==0 || tilt==0?1f:1f-.025f*depth*fall),shrink);
                pose.translate(-px,-py);
                float u=(i%4)/4f,v=(i/4+(depth>0?3:0))/6f;
                g.blit(STONE,-half,-half,half,half,u,u+.25f,v,v+1f/6f);
            } finally {pose.popMatrix();}
        }
    }

    private static float ease(double t){
        t=Math.clamp(t,0,1);
        return (float)(t*t*(3-2*t));
    }
}
