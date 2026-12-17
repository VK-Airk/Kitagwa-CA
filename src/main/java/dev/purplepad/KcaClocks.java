package dev.purplepad;

import com.nucleus.client.KcaChat;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.nucleus.NucleusMod;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import java.util.regex.Pattern;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;
import static com.mojang.brigadier.arguments.IntegerArgumentType.*;

final class KcaClocks {
    private static final Pattern WAIT=Pattern.compile("^SPLIT! You need to wait (.+) before you can play again\\.$",Pattern.CASE_INSENSITIVE);
    private static final Pattern UNIT=Pattern.compile("(\\d+)\\s*(h(?:ours?)?|m(?:in(?:ute)?s?)?|s(?:ec(?:ond)?s?)?)",Pattern.CASE_INSENSITIVE);
    private static long timerEnd,stopwatchStart,elapsed;
    private static boolean running;
    private static int ticks;
    private static long lastTimerSecond=-1,lastWatchSecond=-1;
    private static String timerLabel="",watchLabel="";
    private static java.lang.ref.WeakReference<Object> lastGame=new java.lang.ref.WeakReference<>(null);
    private static net.minecraft.client.player.LocalPlayer ubikPlayer;
    private static long ubikSeconds=-1;
    private static String ubikLabel="";
    static void register(){
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
            net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","ubik_cooldown"),(g,delta)->{
                var cfg=NucleusMod.CONFIG;
                if(!cfg.ubikHud || ubikLabel.isEmpty() || !PurplePadClient.hudEnabled())return;
                var mc=Minecraft.getInstance();
                if(mc.player==null || mc.player!=ubikPlayer || mc.gui.hud.isHidden()
                        || mc.gui.screen() instanceof com.nucleus.client.MoveHudScreen)return;
                int x=cfg.ubikLeft(g.guiWidth(),mc.font.width("Ubik’s Cube  0:00:00"));
                int y=Math.clamp(cfg.ubikY,0,Math.max(0,g.guiHeight()-Math.round(mc.font.lineHeight*cfg.ubikScale)));
                g.pose().pushMatrix();
                g.pose().translate(x,y);g.pose().scale(cfg.ubikScale,cfg.ubikScale);
                com.nucleus.client.HudTint.style().backdrop(g,-4,-3,mc.font.width(ubikLabel)+4,12,cfg.nucleusAccent);
                g.text(mc.font,ubikLabel,0,0,ubikSeconds==0?0xff8de8ac:KcaTheme.PETAL,true);
                g.pose().popMatrix();
            });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
            net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","personal_clocks"),(g,delta)->{
                if(!NucleusMod.CONFIG.clockHud || timerEnd==0 && elapsed==0 && !running || !PurplePadClient.hudEnabled())return;
                var mc=Minecraft.getInstance();
                if(mc.player==null || mc.gui.hud.isHidden() || mc.gui.screen() instanceof com.nucleus.client.MoveHudScreen)return;
                var cfg=NucleusMod.CONFIG;
                int x=cfg.clockLeft(g.guiWidth(),mc.font.width("Stopwatch  0:00:00 (paused)"));
                int top=Math.clamp(cfg.clockY,0,Math.max(0,g.guiHeight()-Math.round(21*cfg.clockScale)));
                g.pose().pushMatrix();g.pose().translate(x,top);g.pose().scale(cfg.clockScale,cfg.clockScale);
                int y=0;
                if(timerEnd!=0){
                    long secs=Math.max(0,timerEnd-System.currentTimeMillis()+999)/1000;
                    if(secs!=lastTimerSecond){lastTimerSecond=secs;timerLabel="Timer  "+format(secs*1000);}
                    y+=11;
                }
                if(running || elapsed>0){
                    long secs=(elapsed+(running?System.nanoTime()-stopwatchStart:0))/1_000_000_000L;
                    if(secs!=lastWatchSecond){lastWatchSecond=secs;watchLabel="Stopwatch  "+format(secs*1000)+(running?"":" (paused)");}
                }
                boolean watching=running || elapsed>0;
                if(cfg.nucleusHudStyle!=HudStyle.SIMPLE){
                    int w=Math.max(timerEnd!=0?mc.font.width(timerLabel):0,watching?mc.font.width(watchLabel):0);
                    com.nucleus.client.HudTint.style().backdrop(g,-4,-3,w+4,watching && timerEnd!=0?23:12,cfg.nucleusAccent);
                }
                if(timerEnd!=0)g.text(mc.font,timerLabel,0,0,KcaTheme.PETAL,true);
                if(watching)g.text(mc.font,watchLabel,0,y,0xffdeeddc,true);
                g.pose().popMatrix();
            });
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->{
            if(screen instanceof AbstractContainerScreen<?> container && screen.getTitle().getString().equals("Split or Steal")
                    && mc.player!=null && skyblock(mc) && NucleusMod.CONFIG.kcaEnabled && (NucleusMod.CONFIG.ubikReminder || NucleusMod.CONFIG.ubikHud)
                    && lastGame.get()!=container.getMenu()){
                lastGame=new java.lang.ref.WeakReference<>(container.getMenu());
                remember(mc,7200);
            }
        });
        ClientReceiveMessageEvents.GAME.register((line,overlay)->{
            if(overlay || !NucleusMod.CONFIG.kcaEnabled || !(NucleusMod.CONFIG.ubikReminder || NucleusMod.CONFIG.ubikHud))return;
            String text=line.getString();
            if(!text.startsWith("SPLIT!"))return;
            var match=WAIT.matcher(text);
            var mc=Minecraft.getInstance();
            if(match.matches() && mc.player!=null && skyblock(mc)){
                long seconds=duration(match.group(1));
                if(seconds>0 && seconds<=7200)remember(mc,seconds);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(++ticks<20)return;
            ticks=0;
            updateUbik(mc);
            if(mc.player==null || !NucleusMod.CONFIG.kcaEnabled)return;
            if(timerEnd!=0 && System.currentTimeMillis()>=timerEnd){
                timerEnd=0;notify(mc,"Timer finished.");
            }
        });
    }
    private static void updateUbik(Minecraft mc){
        var cfg=NucleusMod.CONFIG;
        if(mc.player==null || !cfg.kcaEnabled || !(cfg.ubikHud || cfg.ubikReminder)
                || cfg.ubikDeadlines.isEmpty() || !skyblock(mc)){
            ubikPlayer=null;ubikSeconds=-1;ubikLabel="";
            return;
        }
        String key=mc.player.getUUID().toString();
        Long end=cfg.ubikDeadlines.get(key);
        if(end==null){
            ubikPlayer=null;ubikSeconds=-1;ubikLabel="";
            return;
        }
        long seconds=Math.max(0,end-System.currentTimeMillis()+999)/1000;
        if(seconds==0 && end!=0){
            // Zero records a known ready state and consumes the one-time notification.
            cfg.ubikDeadlines.put(key,0L);cfg.save();
            if(cfg.ubikReminder)notify(mc,"Ubik’s Cube is ready in the Rift!");
        }
        if(ubikPlayer!=mc.player || ubikSeconds!=seconds){
            ubikPlayer=mc.player;ubikSeconds=seconds;
            ubikLabel=seconds==0?"Ubik’s Cube  Ready":"Ubik’s Cube  "+format(seconds*1000);
        }
    }
    private static boolean skyblock(Minecraft mc){
        return mc.getCurrentServer()!=null && com.nucleus.client.SkyBlockDetector.detectsSkyBlock(mc);
    }
    private static void notify(Minecraft mc,String text){
        var line=Component.literal(KcaChat.PREFIX + text);
        mc.gui.hud.getChat().addClientSystemMessage(line);
        mc.gui.hud.setOverlayMessage(line,false);
    }
    private static void remember(Minecraft mc,long seconds){
        NucleusMod.CONFIG.ubikDeadlines.put(mc.player.getUUID().toString(),System.currentTimeMillis()+seconds*1000L);
        NucleusMod.CONFIG.save();
    }
    static long duration(String text){
        var m=UNIT.matcher(text);long seconds=0;
        while(m.find()){
            long n;
            try{n=Long.parseLong(m.group(1));}catch(NumberFormatException e){return 0;}
            if(n>7200)return 0;
            seconds+=n*switch(Character.toLowerCase(m.group(2).charAt(0))){case 'h'->3600;case 'm'->60;default->1;};
        }
        return seconds;
    }
    static String format(long millis){
        long seconds=Math.max(0,millis)/1000;
        long minutes=seconds/60%60, remainder=seconds%60;
        return seconds/3600+(minutes<10?":0":":")+minutes+(remainder<10?":0":":")+remainder;
    }
    private static int say(FabricClientCommandSource s,String message){s.sendFeedback(Component.literal(KcaChat.PREFIX + message));return 1;}
    static void commands(LiteralArgumentBuilder<FabricClientCommandSource> root){
        root.then(literal("timer").executes(c->say(c.getSource(),timerEnd==0?"Start with /kca timer <minutes>.":"Remaining "+format(timerEnd-System.currentTimeMillis()+999)))
            .then(argument("minutes",integer(1,10080)).executes(c->{int n=getInteger(c,"minutes");setTimer(n);return say(c.getSource(),"Timer set for "+n+" min.");}))
            .then(literal("cancel").executes(c->{setTimer(0);return say(c.getSource(),"Timer cancelled.");})));
        var command=literal("stopwatch").executes(c->say(c.getSource(),status()+". Use start, pause, resume or reset."));
        for(String action:new String[]{"start","stop","pause","resume","reset","status"}){
            command.then(literal(action).executes(c->{
                watch(action);
                return say(c.getSource(),status());
            }));
        }
        root.then(command);
    }
    static void setTimer(int minutes){timerEnd=minutes==0?0:System.currentTimeMillis()+60_000L*minutes;}
    static String remaining(){return timerEnd==0?"Timer idle":"Remaining  "+format(timerEnd-System.currentTimeMillis()+999);}
    static boolean running(){return running;}
    static boolean paused(){return elapsed>0 && !running;}
    static void watch(String action){
                long now=System.nanoTime();
                switch(action){
                    case "start"->{if(!running){elapsed=0;stopwatchStart=now;running=true;}}
                    case "stop","pause"->{if(running){elapsed+=now-stopwatchStart;running=false;}}
                    case "resume"->{if(!running){stopwatchStart=now;running=true;}}
                    case "reset"->{elapsed=0;running=false;}
                }
        lastWatchSecond=-1;
    }
    static String status(){return "Stopwatch "+format((elapsed+(running?System.nanoTime()-stopwatchStart:0))/1_000_000L)+(running?" (running)":paused()?" (paused)":" (idle)");}
}
