package dev.purplepad;

import com.nucleus.NucleusMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ClockSettings extends Screen {
    private final Screen parent;
    private EditBox minutes;
    ClockSettings(Screen parent){super(Component.literal("Timer & stopwatch"));this.parent=parent;}
    @Override protected void init(){
        int x=width/2-117,y=height/2-46;
        String previous=minutes==null?"10":minutes.getValue();
        minutes=addRenderableWidget(new EditBox(font,x,y,59,20,Component.literal("Minutes")));
        minutes.setMaxLength(5);minutes.setValue(previous);
        var start=button("Start timer",x+64,y,84,()->KcaClocks.setTimer(Integer.parseInt(minutes.getValue())));
        minutes.setResponder(s->{int n=s.matches("[0-9]{1,5}")?Integer.parseInt(s):0;start.active=n>=1 && n<=10080;});
        int n=previous.matches("[0-9]{1,5}")?Integer.parseInt(previous):0;start.active=n>=1 && n<=10080;
        button("Cancel",x+152,y,82,()->KcaClocks.setTimer(0));
        button(KcaClocks.running()?"Pause":KcaClocks.paused()?"Resume":"Start stopwatch",x,y+64,145,()->{
            KcaClocks.watch(KcaClocks.running()?"pause":KcaClocks.paused()?"resume":"start");rebuildWidgets();
        });
        button("Reset",x+151,y+64,83,()->{KcaClocks.watch("reset");rebuildWidgets();});
        button("Clock HUD  "+(NucleusMod.CONFIG.clockHud?"On":"Off"),x,y+95,114,()->{
            NucleusMod.CONFIG.clockHud=!NucleusMod.CONFIG.clockHud;NucleusMod.CONFIG.save();rebuildWidgets();
        });
        button("Ubik HUD  "+(NucleusMod.CONFIG.ubikHud?"On":"Off"),x+118,y+95,116,()->{
            NucleusMod.CONFIG.ubikHud=!NucleusMod.CONFIG.ubikHud;NucleusMod.CONFIG.save();rebuildWidgets();
        }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Show your Split or Steal cooldown in SkyBlock. The ready alert has its own switch.")));
        button("Move / resize HUD",x,y+118,234,()->com.nucleus.client.MoveHudScreen.open(this));
    }
    private Button button(String name,int x,int y,int w,Runnable action){
        return addRenderableWidget(KcaTheme.tab(name,x,y,w,false,KcaTheme.ROSE,action));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){KcaTheme.backdrop(g,width,height,KcaTheme.Branch.GENERAL);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        int x=width/2-117,y=height/2-46;
        dev.purplepad.KcaTheme.uiText(g,font,"Timer (minutes)",x,y-14,KcaTheme.PETAL,true);
        dev.purplepad.KcaTheme.uiText(g,font,KcaClocks.remaining(),x,y+25,KcaTheme.MUTED,true);
        dev.purplepad.KcaTheme.uiText(g,font,KcaClocks.status(),x,y+49,KcaTheme.PETAL,true);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
