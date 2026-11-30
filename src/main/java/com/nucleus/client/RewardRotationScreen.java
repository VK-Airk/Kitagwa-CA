package com.nucleus.client;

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
    private boolean dirty;
    private int center, panelTop;

    RewardRotationScreen(Screen parent){
        super(Component.literal("3D reward ending pose"));
        this.parent=parent;
        drop=JackpotAnimation.previewItem(NucleusMod.CONFIG.jackpotPreview);
        if(drop==null)drop=JackpotAnimation.DropType.DIVANS_ALLOY;
    }

    @Override protected void init(){
        center=width/2;
        panelTop=(height-180)/2;
        if(popup==null)loadModel();
        int left=center-124;
        addRenderableWidget(NucleusUi.NButton.create(Component.literal(drop.displayName+"  ›"),button->{
            var items=JackpotAnimation.DropType.values();
            drop=items[(drop.ordinal()+1)%items.length];
            loadModel();
            button.setMessage(Component.literal(drop.displayName+"  ›"));
        }).pos(left,panelTop+128).size(109,20).build());
        var cfg=NucleusMod.CONFIG;
        int x=center, w=124;
        addRenderableWidget(new IntSlider(x,panelTop+22,w,"Pitch (X)",-180,180,cfg.rewardPitch,"°",v->{cfg.rewardPitch=v;dirty=true;}));
        addRenderableWidget(new IntSlider(x,panelTop+48,w,"Yaw (Y)",-180,180,cfg.rewardYaw,"°",v->{cfg.rewardYaw=v;dirty=true;}));
        addRenderableWidget(new IntSlider(x,panelTop+74,w,"Roll (Z)",-180,180,cfg.rewardRoll,"°",v->{cfg.rewardRoll=v;dirty=true;}));
        addRenderableWidget(new IntSlider(x,panelTop+100,w,"Size",50,100,cfg.rewardSizePercent,"%",v->{cfg.rewardSizePercent=v;dirty=true;}));
        for(var child:children())if(child instanceof IntSlider slider)slider.accent=cfg.nucleusAccent;
        addRenderableWidget(NucleusUi.NButton.create(Component.literal("Reset pose & size"),button->{
            cfg.rewardPitch=cfg.rewardYaw=cfg.rewardRoll=0;cfg.rewardSizePercent=com.nucleus.NucleusConfig.DEFAULT_REWARD_SIZE;dirty=true;rebuildWidgets();
        }).pos(x,panelTop+128).size(w,20).build());
        addRenderableWidget(NucleusUi.NButton.create(Component.literal("Done"),button->onClose())
            .pos(center-38,panelTop+156).size(76,20).build());
    }

    private void loadModel(){
        try{popup=ItemPopup.preview(drop);}
        catch(RuntimeException error){popup=null;NucleusMod.LOGGER.warn("Could not load rotation preview for {}",drop,error);}
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        KcaTheme.backdrop(g,width,height,KcaTheme.Branch.NUCLEUS);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(!dev.purplepad.BrowseDetail.drawing())g.centeredText(font,getTitle(),center,panelTop+10,KcaTheme.PETAL);
        int x=center-70,y=panelTop+80;
        KcaTheme.panel(g,x-55,y-45,110,90);
        if(popup!=null && !popup.previewFailed)popup.drawPreview(g,x,y,56);
        else g.centeredText(font,"Model unavailable",x,y-4,KcaTheme.MUTED);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public void removed(){if(dirty){NucleusMod.CONFIG.save();dirty=false;}}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}