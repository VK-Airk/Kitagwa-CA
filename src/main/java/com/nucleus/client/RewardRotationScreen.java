package com.nucleus.client;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

import com.nucleus.NucleusMod;
import dev.purplepad.KcaTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Inspect the settled reward pose without playing a jackpot or changing the selected test drop. */
public final class RewardRotationScreen extends Screen {
    private final Screen parent;
    private JackpotAnimation.DropType drop;
    private ItemPopup popup;
    private static final net.minecraft.resources.Identifier HEADING=net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","textures/gui/headings/model_preview.png");
    private static final net.minecraft.resources.Identifier GUIDE=net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","textures/gui/model_guide.png");
    private int pitch,yaw,roll,percent;
    private int center, panelTop;
    private long replayStarted;

    public RewardRotationScreen(Screen parent){
        super(Component.literal("3D reward preview"));
        this.parent=parent;
        var cfg=NucleusMod.CONFIG;
        pitch=cfg.rewardPitch;yaw=cfg.rewardYaw;roll=cfg.rewardRoll;percent=cfg.rewardSizePercent;
        drop=JackpotAnimation.previewItem(NucleusMod.CONFIG.jackpotPreview);
        if(drop==null)drop=JackpotAnimation.DropType.DIVANS_ALLOY;
    }

    @Override protected void init(){
        center=width/2;
        panelTop=(height-180)/2;
        if(popup==null)loadModel();
        addRenderableWidget(dev.purplepad.KcaMenu.windowTab("×",center+109,panelTop,19,19,KcaTheme.PETAL,false,this::onClose));
        int left=center-124;
        addRenderableWidget(dialogButton(drop.displayName+"  ›",left,panelTop+126,109,17,false,button->{
            var items=JackpotAnimation.DropType.values();
            drop=items[(drop.ordinal()+1)%items.length];
            loadModel();
            button.setMessage(Component.literal(drop.displayName+"  ›"));
        }));
        int x=center, w=124;
        addRenderableWidget(new IntSlider(x,panelTop+30,w,"Pitch (X)",-180,180,pitch,"°",v->pitch=v));
        addRenderableWidget(new IntSlider(x,panelTop+55,w,"Yaw (Y)",-180,180,yaw,"°",v->yaw=v));
        addRenderableWidget(new IntSlider(x,panelTop+80,w,"Roll (Z)",-180,180,roll,"°",v->roll=v));
        addRenderableWidget(new IntSlider(x,panelTop+105,w,"Size",50,100,percent,"%",v->percent=v));
        for(var child:children())if(child instanceof IntSlider slider)slider.accent=0xf2a4c7;
        addRenderableWidget(dialogButton("Reset pose",left,panelTop+151,73,19,false,button->{
            pitch=yaw=roll=0;percent=com.nucleus.NucleusConfig.DEFAULT_REWARD_SIZE;rebuildWidgets();
        }));
        addRenderableWidget(dialogButton("Replay spin",center-39,panelTop+151,75,19,false,button->replayStarted=System.nanoTime()));
        addRenderableWidget(dialogButton("Apply",center+59,panelTop+151,65,19,true,button->{
            var cfg=NucleusMod.CONFIG;
            cfg.rewardPitch=pitch;cfg.rewardYaw=yaw;cfg.rewardRoll=roll;cfg.rewardSizePercent=percent;cfg.save();onClose();
        }));
    }

    private net.minecraft.client.gui.components.Button dialogButton(String label,int x,int y,int w,int h,boolean primary,net.minecraft.client.gui.components.Button.OnPress action){
        return new net.minecraft.client.gui.components.Button(x,y,w,h,Component.literal(label),action,m->m.get()){
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
                int tint=isHoveredOrFocused()?0xffffc7df:primary?0xffed9dbc:0xff695467;
                KcaTheme.rounded(g,getX(),getY(),w,h,3,tint);
                KcaTheme.rounded(g,getX()+1,getY()+1,w-2,h-2,2,primary?0xff493144:0xff302735);
                dev.purplepad.MenuType.center(g,getMessage().getString(),getX()+w/2,getY()+(h-10)/2,10,primary?0xfff4b3d0:0xffeadce7);
            }
        };
    }
    private boolean rotating;
    private double initialX,initialY;
    private int initialPitch,initialYaw;
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){
        if(e.button()==MOUSE_BUTTON_LEFT && Math.abs(e.x()-center+70)<=45 && Math.abs(e.y()-panelTop-80)<=45){
            replayStarted=0;rotating=true;initialX=e.x();initialY=e.y();
            initialPitch=pitch;initialYaw=yaw;return true;
        }
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){
        if(!rotating)return super.mouseDragged(e,dx,dy);
        pitch=Math.clamp(initialPitch+(int)Math.round((e.y()-initialY)*2),-180,180);
        yaw=Math.floorMod(initialYaw+(int)Math.round((e.x()-initialX)*2)+180,360)-180;
        for(var child:children())if(child instanceof IntSlider slider)slider.previewPose(pitch,yaw);
        return true;
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){
        if(rotating){rotating=false;return true;}
        return super.mouseReleased(e);
    }
    private void loadModel(){
        replayStarted=0;
        try{popup=ItemPopup.preview(drop);}
        catch(RuntimeException error){popup=null;NucleusMod.LOGGER.warn("Could not load rotation preview for {}",drop,error);}
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(!(minecraft.gui.screen() instanceof dev.purplepad.MenuPopup))KcaTheme.backdrop(g,width,height,KcaTheme.Branch.NUCLEUS);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        KcaTheme.rounded(g,center-136,panelTop+1,276,182,6,0x770d0911);
        KcaTheme.rounded(g,center-138,panelTop-2,276,181,6,0xff9c728e);
        KcaTheme.rounded(g,center-137,panelTop-1,274,179,5,0xff2f2634);
        if(NucleusMod.CONFIG.helveticaMenuFont)dev.purplepad.MenuType.draw(g,"3D reward preview",center-124,panelTop+5,14,KcaTheme.PETAL);
        else g.blit(HEADING,center-124,panelTop+3,center+38,panelTop+23,0,1,0,1);
        g.fill(center-124,panelTop+24,center+124,panelTop+25,0xff544152);
        int x=center-70,y=panelTop+80;
        g.blit(GUIDE,x-45,y-45,x+45,y+45,0,1,0,1);
        boolean dye=drop==JackpotAnimation.DropType.JADE_DYE;
        float phase=replayStarted==0?1:JackpotAnimation.turnProgress((System.nanoTime()-replayStarted)*(dye?1.17:1)/1_700_000_000d);
        float spin=phase>=1?0:(dye?1080:360)*phase;
        if(phase>=1)replayStarted=0;
        if(popup!=null && !popup.previewFailed)popup.drawPreview(g,x,y,56,pitch,yaw,roll,percent,spin,phase);
        else dev.purplepad.KcaTheme.uiCenter(g,font,"Model unavailable",x,y-4,KcaTheme.MUTED);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public void onClose(){dev.purplepad.MenuPopup.close(parent);}
}
