package dev.purplepad;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** A modal input surface over the still-visible settings page. */
public final class MenuPopup extends Screen {
    private static boolean painting;
    static boolean painting(){return painting;}
    final KcaMenu underlay;
    final Screen dialog;
    private final int panelWidth,panelHeight;
    private float scale,x,y,grabX,grabY;
    private boolean moving;

    MenuPopup(KcaMenu underlay,Screen dialog){
        super(dialog.getTitle());
        this.underlay=underlay;
        this.dialog=dialog;
        boolean model=dialog instanceof com.nucleus.client.RewardRotationScreen;
        panelWidth=model?306:SecretMessageScreen.W;
        panelHeight=model?202:SecretMessageScreen.H;
    }
    @Override protected void init(){
        if(underlay.width!=width || underlay.height!=height)underlay.init(width,height);
        int w=underlay.windowW,h=underlay.windowH+18;
        scale=Math.min(w*.76f/panelWidth,h*.85f/panelHeight);
        x=underlay.windowX+(w-panelWidth*scale)/2;
        y=underlay.windowY+(h-panelHeight*scale)/2;
        dialog.init(panelWidth,panelHeight);
    }
    public static void close(Screen fallback){
        var gui=Minecraft.getInstance().gui;
        gui.setScreen(gui.screen() instanceof MenuPopup popup?popup.underlay:fallback);
    }
    private double lx(double v){return (v-x)/scale;}
    private double ly(double v){return (v-y)/scale;}
    private MouseButtonEvent local(MouseButtonEvent e){return new MouseButtonEvent(lx(e.x()),ly(e.y()),e.buttonInfo());}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        underlay.extractRenderState(g,-10000,-10000,dt);
        g.nextStratum();
        g.fill(underlay.windowX,underlay.windowY,underlay.windowX+underlay.windowW,underlay.windowY+18+underlay.windowH,0xa2110d17);
        g.nextStratum();
        var p=g.pose();p.pushMatrix();
        try{
            p.translate(x,y);p.scale(scale,scale);
            painting=true;
            dialog.extractRenderState(g,(int)lx(mx),(int)ly(my),dt);
            g.extractDeferredElements((int)lx(mx),(int)ly(my),dt);
        }finally{painting=false;p.popMatrix();}
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){if(dialog.mouseClicked(local(e),twice))return true;
        double px=lx(e.x()),py=ly(e.y());
        if(e.button()==MOUSE_BUTTON_LEFT && px>=12 && px<panelWidth-12 && py>=8 && py<=36){
            moving=true;grabX=(float)e.x()-x;grabY=(float)e.y()-y;
        }
        return true;}
    @Override public boolean mouseReleased(MouseButtonEvent e){if(moving){moving=false;return true;}dialog.mouseReleased(local(e));return true;}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(moving){
            x=Math.clamp((float)e.x()-grabX,underlay.windowX,underlay.windowX+underlay.windowW-panelWidth*scale);
            y=Math.clamp((float)e.y()-grabY,underlay.windowY,underlay.windowY+underlay.windowH+18-panelHeight*scale);
        }else dialog.mouseDragged(local(e),dx/scale,dy/scale);
        return true;}
    @Override public void mouseMoved(double x,double y){dialog.mouseMoved(lx(x),ly(y));}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){dialog.mouseScrolled(lx(x),ly(y),dx,dy);return true;}
    @Override public boolean keyPressed(KeyEvent e){return dialog.keyPressed(e);}
    @Override public boolean keyReleased(KeyEvent e){return dialog.keyReleased(e);}
    @Override public boolean charTyped(CharacterEvent e){return dialog.charTyped(e);}
    @Override public void tick(){dialog.tick();}
    @Override public void removed(){dialog.removed();}
    @Override public boolean isPauseScreen(){return underlay.isPauseScreen();}
    @Override public void onClose(){dialog.onClose();}
}
