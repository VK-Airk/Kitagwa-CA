package dev.purplepad;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Keep settings on the same canvas as the branch map. Delegate input in the page's own coordinates. */
public final class KcaWindow extends Screen {
    private final Screen page;
    private final long openedAt=System.nanoTime();
    private int x,y,w,h;
    private float scale;
    private int gesture,grabX,grabY;
    private void remember(){KcaMenu.frameX=x;KcaMenu.frameY=y;KcaMenu.frameW=w;KcaMenu.frameH=h;}
    private boolean pointerDown;
    private KcaWindow(Screen page){super(page.getTitle());this.page=page;}
    public static Screen wrap(Screen next){
        if(next instanceof KcaMenu menu && menu.home()){
            menu.resumeNavigation();
            return menu;
        }
        if(next==null || next instanceof KcaWindow || next instanceof MenuPopup)return next;
        String pkg=next.getClass().getPackageName();
        if(!pkg.equals("dev.purplepad") && !pkg.equals("com.nucleus.client"))return next;
        String name=next.getClass().getSimpleName();
        if(name.equals("MoveHudScreen") || name.endsWith("HudEditor"))return next;
        Screen previous=net.minecraft.client.Minecraft.getInstance().gui.screen();
        if(previous instanceof KcaMenu menu && menu.home() && (next instanceof com.nucleus.client.RewardRotationScreen || next instanceof SecretMessageScreen))
            return new MenuPopup(menu,next);
        return new BrowseDetail(next);
    }
    @Override protected void init(){
        w=Math.min(Math.max(1,width-4),KcaMenu.frameW>0?KcaMenu.frameW:Math.min(KcaMenu.CLASSIC_WIDTH,width*9/10));
        h=Math.min(Math.max(1,height-22),KcaMenu.frameH>0?KcaMenu.frameH:KcaMenu.CLASSIC_HEIGHT);
        x=Math.clamp(KcaMenu.frameX<0?(width-w)/2:KcaMenu.frameX,0,width-w);
        y=Math.clamp(KcaMenu.frameY<0?(height-h-18)/2:KcaMenu.frameY,0,Math.max(0,height-h-18));
        layoutPage();

    }
    private void layoutPage(){
        scale=Math.min(1f,Math.min(w/425f,h/245f));
        page.init(Math.round(w/scale),Math.round(h/scale));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){g.fill(0,0,width,height,0x77000000);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(x,y,x+w,y+h+18,KcaMenu.CLASSIC_BODY);
        g.fill(x,y,x+w,y+18,KcaMenu.CLASSIC_BAR);
        g.text(font,"Kitagawa Codex Addons",x+7,y+5,KcaTheme.PETAL,false);
        KcaTheme.button(g,x+w-55,y,50,18,mx>=x+w-55 && mx<x+w-5 && my>=y && my<y+18,true,KcaTheme.MUTED);
        g.centeredText(font,"Back",x+w-30,y+5,KcaTheme.PETAL);
        g.enableScissor(x+1,y+18,x+w-1,y+18+h-1);
        var pose=g.pose();pose.pushMatrix();
        try{
            pose.translate(x,y+18);pose.scale(scale,scale);
            page.extractBackground(g,(int)localX(mx),(int)localY(my),dt);
            g.nextStratum();
            page.extractRenderState(g,(int)localX(mx),(int)localY(my),dt);
            g.extractDeferredElements((int)localX(mx),(int)localY(my),dt);
        }finally{pose.popMatrix();g.disableScissor();}
        if(com.nucleus.NucleusMod.CONFIG.menuEffects){
            float remaining=1f-(System.nanoTime()-openedAt)/140_000_000f;
            if(remaining>0){
                g.nextStratum();
                g.fill(x+1,y+18,x+w-1,y+h+17,((int)(96*remaining)<<24)|(KcaMenu.CLASSIC_BODY&0xffffff));
            }
        }
        g.fill(x+w-13,y+h+14,x+w-3,y+h+15,KcaTheme.MUTED);
        g.fill(x+w-9,y+h+11,x+w-3,y+h+12,KcaTheme.MUTED);
    }
    public static net.minecraft.client.gui.navigation.ScreenRectangle contentClip(){
        Screen screen=net.minecraft.client.Minecraft.getInstance().gui.screen();
        if(screen instanceof KcaWindow win)return new net.minecraft.client.gui.navigation.ScreenRectangle(win.x+1,win.y+18,win.w-2,win.h-1);
        if(screen instanceof BrowseDetail detail)return detail.contentClipRect();
        return null;
    }
    private double localX(double v){return (v-x)/scale;}
    private double localY(double v){return (v-y-18)/scale;}
    private MouseButtonEvent local(MouseButtonEvent e){return new MouseButtonEvent(localX(e.x()),localY(e.y()),e.buttonInfo());}
    private boolean inside(double mx,double my){return mx>=x && mx<x+w && my>=y+18 && my<y+18+h;}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(e.button()==MOUSE_BUTTON_LEFT && e.x()>=x+w-55 && e.x()<x+w-5 && e.y()>=y && e.y()<y+18){onClose();return true;}
        if(e.button()==MOUSE_BUTTON_LEFT && e.x()>=x && e.x()<x+w && e.y()>=y && e.y()<y+h+18){
            if(e.y()<y+18){gesture=1;grabX=(int)e.x()-x;grabY=(int)e.y()-y;return true;}
            if(e.x()>=x+w-14 && e.y()>=y+h+4){
                gesture=2;grabX=x+w-(int)e.x();grabY=y+h+18-(int)e.y();return true;
            }
        }
        pointerDown=inside(e.x(),e.y());
        return pointerDown && page.mouseClicked(local(e),twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(gesture==1){
            x=Math.clamp((int)e.x()-grabX,0,width-w);
            y=Math.clamp((int)e.y()-grabY,0,Math.max(0,height-h-18));
        }else if(gesture==2){
            int maxW=width-x,maxH=height-y-18;
            int newW=Math.clamp((int)e.x()-x+grabX,Math.min(260,maxW),maxW);
            int newH=Math.clamp((int)e.y()-y-18+grabY,Math.min(150,maxH),maxH);
            if(newW!=w || newH!=h){w=newW;h=newH;layoutPage();}
        }else return pointerDown && page.mouseDragged(local(e),dx/scale,dy/scale);
        remember();return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){if(gesture!=0){gesture=0;return true;}boolean down=pointerDown;pointerDown=false;return down && page.mouseReleased(local(e));}
    @Override public void mouseMoved(double mx,double my){page.mouseMoved(localX(mx),localY(my));}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){return inside(mx,my) && page.mouseScrolled(localX(mx),localY(my),dx,dy);}
    @Override public boolean keyPressed(KeyEvent e){return page.keyPressed(e);}
    @Override public boolean keyReleased(KeyEvent e){return page.keyReleased(e);}
    @Override public boolean charTyped(CharacterEvent e){return page.charTyped(e);}
    @Override public void tick(){page.tick();}
    @Override public void added(){page.added();}
    @Override public void removed(){page.removed();}
    @Override public boolean isPauseScreen(){return page.isPauseScreen();}
    @Override public void onClose(){page.onClose();}
}
