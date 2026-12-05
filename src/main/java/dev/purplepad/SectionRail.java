package dev.purplepad;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nucleus.client.mixin.GuiSceneAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/** Diamonds and the continuous track share the same vertical anchors. */
record SectionRail(float[] xs,float[] lifts,int baseline,int accent,Matrix3x2f pose,
                   ScreenRectangle bounds) implements GuiElementRenderState {
    static SectionRail draw(GuiGraphicsExtractor g,SectionRail previous,DiamondControl[] stops,int windowX,
                            int left,int right,int baseline,int hot,float blend,int accent){
        if(right<=left)return null;
        boolean changed=previous==null || previous.xs.length!=stops.length+2 || previous.xs[0]!=left ||
            previous.xs[previous.xs.length-1]!=right || previous.baseline!=baseline || previous.accent!=accent ||
            !previous.pose.equals(g.pose(),0f);
        for(int i=0;i<stops.length;i++){
            DiamondControl stop=stops[i];
            int x=stop.getX()+stop.getWidth()/2-windowX;
            float target=x==hot?7:0;
            stop.railLift+=(target-stop.railLift)*blend;
            if(Math.abs(target-stop.railLift)<.015f)stop.railLift=target;
            changed=changed || (previous.xs[i+1]!=x || previous.lifts[i+1]!=stop.railLift);
        }
        if(changed){
            float[] xs=new float[stops.length+2],lifts=new float[xs.length];
            xs[0]=left;xs[xs.length-1]=right;
            for(int i=0;i<stops.length;i++){
                xs[i+1]=stops[i].getX()+stops[i].getWidth()/2-windowX;lifts[i+1]=stops[i].railLift;
            }
            var pose=new Matrix3x2f(g.pose());
            var bounds=new ScreenRectangle(left,baseline-9,right-left+1,12).transformMaxBounds(pose);
            previous=new SectionRail(xs,lifts,baseline,accent,pose,bounds);
        }
        ((GuiSceneAccessor)g).kcaSceneState().addGuiElement(previous);
        return previous;
    }
    public RenderPipeline pipeline(){return RenderPipelines.GUI;}
    public TextureSetup textureSetup(){return TextureSetup.noTexture();}
    public ScreenRectangle scissorArea(){return bounds;}
    public void buildVertices(VertexConsumer out){
        for(int i=1;i<xs.length;i++){
            int steps=Math.abs(lifts[i]-lifts[i-1])<.02f?1:Math.clamp((int)(xs[i]-xs[i-1])/3,6,28);
            float x=xs[i-1],y=baseline-lifts[i-1];
            int color=ink(lifts[i-1]);
            for(int j=1;j<=steps;j++){
                float u=j/(float)steps;
                float lift=lifts[i-1]+(lifts[i]-lifts[i-1])*u*u*(3-2*u);
                float nx=xs[i-1]+(xs[i]-xs[i-1])*u,ny=baseline-lift;
                int next=ink(lift);
                band(out,x,y,nx,ny,-.65f,-.28f,color&0xffffff,color,next&0xffffff,next);
                band(out,x,y,nx,ny,-.28f,.28f,color,color,next,next);
                band(out,x,y,nx,ny,.28f,.65f,color,color&0xffffff,next,next&0xffffff);
                x=nx;y=ny;color=next;
            }
        }
    }
    private int ink(float lift){return KcaTheme.tint(0xff715f71,accent,Math.round(100*lift/7));}
    private void band(VertexConsumer out,float x,float y,float nx,float ny,float top,float bottom,
                      int a,int b,int c,int d){
        out.addVertexWith2DPose(pose,x,y+top).setColor(a);
        out.addVertexWith2DPose(pose,x,y+bottom).setColor(b);
        out.addVertexWith2DPose(pose,nx,ny+bottom).setColor(d);
        out.addVertexWith2DPose(pose,nx,ny+top).setColor(c);
    }
}
