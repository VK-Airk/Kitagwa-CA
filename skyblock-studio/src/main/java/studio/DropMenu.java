package studio;

import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class DropMenu extends Screen {
    private final Screen parent;
    private final String[] items;
    private final int anchorX,anchorY,anchorW,selected;
    private final IntConsumer action;
    private int first,count,x,y,w,h;
    static void open(Screen parent,int x,int y,int w,String[] items,int selected,IntConsumer action){
        Minecraft.getInstance().gui.setScreen(new DropMenu(parent,x,y,w,items,selected,action));
    }
    private DropMenu(Screen parent,int x,int y,int w,String[] items,int selected,IntConsumer action){
        super(Component.literal("Select an option"));this.parent=parent;this.items=items;
        this.selected=selected;this.action=action;anchorX=x;anchorY=y;anchorW=w;
        first=Math.max(0,selected-3);
    }
    @Override protected void init(){
        count=Math.min(items.length,Math.max(1,Math.min(10,(height-36)/18)));
        first=Math.clamp(first,0,items.length-count);
        h=count*18+(count<items.length?20:0);
        w=Math.min(width-12,Math.max(114,anchorW));
        x=Math.clamp(anchorX,6,width-w-6);
        y=anchorY+19+h<=height-6?anchorY+19:Math.clamp(anchorY-h-2,6,height-h-6);
        for(int i=0;i<count;i++){
            int n=first+i;
            addRenderableWidget(Button.builder(Component.literal((n==selected?"> ":"")+items[n]),b->{action.accept(n);onClose();})
                .bounds(x,y+18*i,w,18).build());
        }
        if(count<items.length){
            addRenderableWidget(Button.builder(Component.literal("Previous"),b->page(-count)).bounds(x,y+18*count+2,w/2-1,18).build()).active=first>0;
            addRenderableWidget(Button.builder(Component.literal("Next"),b->page(count)).bounds(x+w/2+1,y+18*count+2,w/2-1,18).build()).active=first+count<items.length;
        }
    }
    private void page(int delta){first+=delta;rebuildWidgets();}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(dy!=0)page(dy>0?-1:1);return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        if(e.x()<x || e.x()>x+w || e.y()<y || e.y()>y+h){onClose();return true;}
        return super.mouseClicked(e,dbl);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(parent.width==width && parent.height==height)parent.extractRenderState(g,-1,-1,dt);
        g.fill(0,0,width,height,0x98050910);
        g.fill(x-2,y-2,x+w+2,y+h+2,0xffe0b76d);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
