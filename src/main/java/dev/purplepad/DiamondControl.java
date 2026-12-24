package dev.purplepad;

import com.nucleus.NucleusMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.function.BooleanSupplier;

/** A single coordinate system for the face, outline, inset and pointer target. */
public final class DiamondControl extends Button {
    static Identifier texture(String key){return Identifier.fromNamespaceAndPath("kca","textures/nav/"+key+".png");}
    private static final Identifier FACE=texture("face"), RIM=texture("rim"), SMALL_RIM=texture("rail_rim"), INSET=texture("inset");
    private final String label;
    private final Identifier icon;
    private final int radius,caption,cell;
    private final boolean rail;
    float railLift;
    boolean rail(){return rail;}
    private final float vEnd;
    private final BooleanSupplier current;
    private float emphasis;
    private long lastFrame;
    static final int INSIDE=0, BELOW=1, ABOVE=2, RIGHT=3;
    DiamondControl(int cx,int cy,int radius,int cell,String label,Identifier icon,float vEnd,int caption,
                   boolean rail,BooleanSupplier current,Runnable action){
        super(cx-cell/2,cy-radius,cell,rail?32:2*radius,Component.literal(label),b->action.run(),DEFAULT_NARRATION);
        this.label=rail?MenuType.fit(label,cell-2,6.6f):label;this.icon=icon;this.radius=radius;this.cell=cell;this.vEnd=vEnd;
        this.caption=caption;this.rail=rail;this.current=current;
    }
    private static void layer(GuiGraphicsExtractor g,Identifier id,int x,int y,int r,int color){
        g.blit(RenderPipelines.GUI_TEXTURED,id,x-r,y-r,0f,0f,2*r,2*r,128,128,128,128,color);
    }
    public static void marker(GuiGraphicsExtractor g,int x,int y,int r,int accent,float strength,boolean solid){
        layer(g,FACE,x,y,r,0xff241c28);
        layer(g,r<=9?SMALL_RIM:RIM,x,y,r,KcaTheme.tint(0xff826e81,accent,Math.round(100*strength)));
        if(strength>0)layer(g,INSET,x,y,r,((int)((solid?255:122)*strength)<<24)|(accent&0xffffff));
    }
    @Override public boolean isMouseOver(double x,double y){
        if(!visible || !active)return false;
        if(rail)return super.isMouseOver(x,y) || (current.getAsBoolean() && Math.abs(x-getX()-cell/2)+Math.abs(y-(getY()+radius-7))<=radius);
        int lift=current.getAsBoolean()?5:0;
        return Math.abs(x-getX()-cell/2)+Math.abs(y-getY()-radius+lift)<=radius;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        return isMouseOver(e.x(),e.y()) && super.mouseClicked(e,twice);
    }
    @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
        boolean selected=current.getAsBoolean(),hot=isMouseOver(mx,my) || isFocused();
        int x=getX()+cell/2,base=getY()+radius,y=base-(rail?0:(selected?5:0));
        long now=System.nanoTime();
        float target=selected || hot?1:0;
        if(selected || !NucleusMod.CONFIG.menuEffects || lastFrame==0)emphasis=target;
        else emphasis+=(target-emphasis)*Math.min(1f,(now-lastFrame)*0.000000022f);
        lastFrame=now;
        int accent=NucleusMod.CONFIG.navigationAccent;
        if(rail){
            g.pose().pushMatrix();g.pose().translate(0,-railLift);
            marker(g,x,y,radius,accent,0,false);
            if(selected){
                layer(g,SMALL_RIM,x,y,radius,(255<<24)|(accent&0xffffff));
                layer(g,FACE,x,y,Math.max(2,radius-2),(255<<24)|(accent&0xffffff));
            }
            g.pose().popMatrix();
        }else if(caption==INSIDE && label.isEmpty()){
            layer(g,FACE,x,y,radius,0xff29202c);
            layer(g,RIM,x,y,radius,accent);
            layer(g,SMALL_RIM,x,y,radius-2,0xff795f72);
        }else marker(g,x,y,radius,accent,emphasis,false);
        if(icon!=null){
            boolean art=icon.getPath().startsWith("portraits/");
            int size=Math.max(3,Math.round(radius*(art?(caption==INSIDE && !label.isEmpty()?.59f:.85f):caption==INSIDE?.38f:.46f)));
            int iy=y-(caption==INSIDE && !label.isEmpty()?radius/5:0);
            if(vEnd==1)CenteredIcon.draw(g,icon,x,iy,size);
            else g.blit(icon,x-size,iy-size,x+size,iy+size,0,1,0,vEnd);
        }
        float size=rail?6.6f:caption==INSIDE?Math.min(Math.clamp(radius*.24f,6f,10f),radius*1.15f*8f/Math.max(1,MenuType.width(label,8))):8f;
        int color=(rail?selected:hot || selected)?accent:0xfff1e4ed;
        if(caption==RIGHT)MenuType.draw(g,label,x+radius+3,y-4,size,color);
        else MenuType.center(g,label,x,rail?base+6:caption==ABOVE?base-radius-10:
            caption==BELOW?base+radius+1:y+radius/3,size,color);
    }
}
