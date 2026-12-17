package dev.purplepad;

import com.nucleus.client.KcaChat;

import com.nucleus.NucleusMod;
import com.nucleus.NucleusConfig.RagStyle;
import com.nucleus.client.MoveHudScreen;
import com.nucleus.client.SkyBlockDetector;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.Gizmos;
import com.nucleus.client.TerrorStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class CombatDisplay {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Identifier SKILLS = DiamondControl.texture("skills");
    private static final Identifier GAUGES=DiamondControl.texture("rag_gauges");
    private static final String[] LABELS = new String[CombatRules.DURATION + 1];
    static { for (int i=0;i<LABELS.length;i++) LABELS[i]=CombatRules.seconds(i); }
    private static final RagCast CAST = new RagCast();
    private static int ticks, checkedAt;
    private static boolean fallback, painted;
    private static long debugUntil, reportAt;
    private static int pings;
    private static long lastTick, previewEnd;
    private static String lastSignal="No cast detected this session.";
    private static boolean wearing, upgraded;
    private static int wearerId=Integer.MIN_VALUE;

    static void register() {
        if (KcaEdition.KUUDRA) LevelRenderEvents.BEFORE_GIZMOS.register(ctx -> drawRange());
        if (!KcaEdition.DUNGEONS) return;
        UseItemCallback.EVENT.register((player,world,hand)->{
            if (hand==InteractionHand.MAIN_HAND && player==Minecraft.getInstance().player && listening())
                use(player.getMainHandItem());
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("kca","ragnarock"), (g,delta) -> {
                var cfg=NucleusMod.CONFIG;
                if ((ticks==0 && previewEnd==0 && !CAST.pending()) || !PurplePadClient.hudEnabled()) return;
                long now=System.nanoTime();
                if (now>=previewEnd) previewEnd=0;
                int left=previewEnd!=0?(int)Math.ceil((previewEnd-now)/50_000_000d):cfg.ragHud?ticks:0;
                int charge=left==0 && cfg.ragHud ? CAST.chargeTicks(now/1_000_000L) : 0;
                if (left<=0 && charge<=0) return;
                var mc=Minecraft.getInstance();
                if (mc.gui.hud.isHidden() || mc.level==null || mc.gui.screen() instanceof MoveHudScreen) return;
                if(charge>0) {
                    String label="Cast "+LABELS[charge];
                    var b=CounterPlacement.at(g.guiWidth(),g.guiHeight(),(int)Math.ceil(mc.font.width(label)*cfg.ragScale),
                        (int)Math.ceil(10*cfg.ragScale),cfg.ragX,cfg.ragY);
                    var pose=g.pose();
                    pose.pushMatrix();pose.translate(b.x(),b.y());pose.scale(cfg.ragScale,cfg.ragScale);
                    g.text(mc.font,label,0,0,0xffffcf89,true);
                    pose.popMatrix();
                } else {
                    var b=box(mc.font,g.guiWidth(),g.guiHeight(),cfg.ragScale);
                    draw(g,mc.font,b.x(),b.y(),cfg.ragScale,left);
                }
                painted=true;
            });
    }

    private static String id(ItemStack stack) {
        var data=stack.get(DataComponents.CUSTOM_DATA);
        if (data==null) return "";
        var tag=data.copyTag();
        if (!tag.contains("id")) tag=tag.getCompoundOrEmpty("ExtraAttributes");
        return tag.getStringOr("id","");
    }

    private static boolean listening() {
        var cfg=NucleusMod.CONFIG;
        return cfg.kcaEnabled && (cfg.ragHud || cfg.ragChat || debugUntil!=0);
    }

    private static boolean axe(ItemStack stack) {
        return "RAGNAROCK_AXE".equals(id(stack));
    }

    private static int strength(ItemStack stack) {
        var lore=stack.get(DataComponents.LORE);
        if(lore!=null) for(var line:lore.lines()) {
            int gain=CombatRules.bonus(line.getString());
            if(gain>0) return gain;
        }
        return 0;
    }

    private static void use(ItemStack item) {
        if(ticks>0 || CAST.pending()) return;
        if(!axe(item)) {
            if(debugUntil!=0) trace("Right click seen, main hand is not RAGNAROCK_AXE.");
            return;
        }
        start(item,false);
    }

    private static void start(ItemStack item,boolean server) {
        if(!CAST.start(System.nanoTime()/1_000_000L,CAST.pending()?0:strength(item),server)) return;
        previewEnd=0;
        lastSignal=server?"Server reported CASTING IN.":"Axe use detected. Waiting for the server.";
        trace(lastSignal);
    }

    public static void actionBar(String text) {
        if(!listening()) return;
        var signal=RagCast.parse(text);
        if(signal==RagCast.Signal.NONE) return;
        if(signal==RagCast.Signal.CANCELLED) {
            if(CAST.pending()) cancel("Server cancelled the channel.");
            return;
        }
        if(ticks>0) return;
        var player=Minecraft.getInstance().player;
        if(player==null) return;
        var item=player.getMainHandItem();
        if(signal==RagCast.Signal.CHARGING) {
            if(!CAST.charging() && axe(item)) start(item,true);
        } else complete(item,true,"action bar");
    }

    static void message(String text) {
        if(text.startsWith("Ragnarock was cancelled due to ")) cancel("Ragnarock cancelled by damage.");
        else if(CAST.pending() && !CAST.charging() && text.startsWith("This ability is on cooldown"))
            cancel("Ability on cooldown.");
    }

    private static void cancel(String reason) {
        CAST.cancel(System.nanoTime()/1_000_000L);
        ticks=0;
        reportAt=0;
        lastSignal=reason;
        trace(reason);
    }

    // Read the sound before playback filtering. All state changes stay on the client thread.
    public static void sound(Holder<SoundEvent> sound,float pitch,int entityId) {
        String path=sound.value().location().getPath();
        if(!CombatRules.wolfCue(path)) return;
        var mc=Minecraft.getInstance();
        if(mc.isSameThread()) cue(path,pitch,entityId);
        else mc.execute(()->cue(path,pitch,entityId));
    }

    private static void cue(String path,float pitch,int entityId) {
        if(!listening() || ticks>0) return;
        var p=Minecraft.getInstance().player;
        if(p==null || (entityId!=-1 && entityId!=p.getId())) return;
        if(debugUntil!=0) trace(path+" pitch "+pitch);
        complete(p.getMainHandItem(),CombatRules.completion(path,pitch),"sound");
    }

    private static void complete(ItemStack item,boolean strict,String source) {
        long now=System.nanoTime();
        boolean pending=CAST.pending();
        if(!CAST.confirm(now/1_000_000L,axe(item),strict)) return;
        lastSignal="Confirmed by "+source+".";
        trace(lastSignal);
        previewEnd=0;
        ticks=CombatRules.DURATION;
        lastTick=now;
        fallback=false;
        if(debugUntil!=0) scheduleReport(now);
        if(!NucleusMod.CONFIG.ragChat) return;
        int gain=pending?CAST.gain():strength(item);
        local(CombatRules.ragMessage(NucleusMod.CONFIG.ragMessage,gain));
    }

    private static void local(String message) {
        Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal(KcaChat.PREFIX + message));
    }

    private static void trace(String message) {
        if(debugUntil!=0) local("Rag · "+message);
    }

    static void tick() {
        if(reportAt!=0) pings++;
        if(ticks>0 && !fallback) {
            ticks--;
            lastTick=System.nanoTime();
        }
    }

    static void clientTick() {
        if(ticks==0 && !CAST.pending() && debugUntil==0 && reportAt==0) return;
        long now=System.nanoTime();
        if(CAST.expired(now/1_000_000L)) {
            lastSignal=CAST.charging()?"Channel seen, no completion received.":"Axe use seen, no server confirmation.";
            CAST.reset();
            trace(lastSignal);
        }
        if(ticks>0 && (fallback || now-lastTick>=500_000_000L)) {
            if(!fallback) trace("Server ticks missing. Using the local clock.");
            fallback=true;
            int elapsed=(int)Math.min(ticks,(now-lastTick)/50_000_000L);
            ticks-=elapsed;
            lastTick+=elapsed*50_000_000L;
        }
        if(reportAt!=0 && now>=reportAt) {
            local("Rag · "+(painted?"HUD draw ran":"HUD draw skipped")+" · "+pings+" server ticks in 1s.");
            reportAt=0;
        }
        if(debugUntil!=0 && now>=debugUntil) {
            trace("Check finished. "+lastSignal);
            debugUntil=0;
        }
    }

    static void reset() {
        CAST.reset();
        ticks=0;
        previewEnd=debugUntil=reportAt=0;
        fallback=false;
        wearerId=Integer.MIN_VALUE;
        lastSignal="No cast detected in this world.";
    }

    private static void scheduleReport(long now) {
        painted=false;
        pings=0;
        reportAt=now+1_000_000_000L;
    }

    static String debug() {
        var mc=Minecraft.getInstance();
        if(!NucleusMod.CONFIG.kcaEnabled) return "Enable KCA first.";
        if(mc.player==null) return "Join a world first.";
        debugUntil=System.nanoTime()+30_000_000_000L;
        String held=axe(mc.player.getMainHandItem())?"Axe recognized.":"Equip the Ragnarock Axe.";
        return "Rag check · 30s. "+held+" Right-click once and keep holding it. "+lastSignal;
    }

    static String test() {
        var cfg=NucleusMod.CONFIG;
        if (!cfg.kcaEnabled || !cfg.showGameplayHud) return "Enable KCA and gameplay HUD first.";
        if (Minecraft.getInstance().gui.hud.isHidden()) return "Show Minecraft's HUD with F1 first.";
        if(ticks>0 || CAST.pending()) return "Live cast in progress. "+lastSignal;
        long now=System.nanoTime();
        scheduleReport(now);
        previewEnd=now+10_000_000_000L;
        return "10s Ragnarock preview. Live HUD "+(cfg.ragHud?"on":"off")+", chat "+(cfg.ragChat?"on":"off")+". "+lastSignal;
    }

    static int width(Font font) {
        var style=NucleusMod.CONFIG.ragStyle;
        return style==RagStyle.TIMER?font.width("10.0"):style.width;
    }
    static int height() { return NucleusMod.CONFIG.ragStyle.height; }
    static CounterPlacement box(Font font,int w,int h,float scale) {
        var cfg=NucleusMod.CONFIG;
        return CounterPlacement.at(w,h,(int)Math.ceil(width(font)*scale),(int)Math.ceil(height()*scale),cfg.ragX,cfg.ragY);
    }

    static void draw(GuiGraphicsExtractor g,Font font,int x,int y,float scale,int left) {
        var pose=g.pose();
        pose.pushMatrix();pose.translate(x,y);pose.scale(scale,scale);
        var cfg=NucleusMod.CONFIG;
        int color=0xff000000|cfg.ragSwordColor;
        switch(cfg.ragStyle){
            case TIMER -> {
                String label=LABELS[left];
                g.text(font,label,(width(font)-font.width(label))/2,0,0xff000000|cfg.ragTimerColor,true);
            }
            case SWORD -> {
                int sword=0xff000000|cfg.ragBladeColor;
                // Lift the shade floor for dark hex colors, keeping the main face exact.
                layer(g,0,0,76,14,28,28,KcaTheme.tint(sword,-1,16));
                int h=CombatRules.fillPixels(left,20), y0=20-h;
                if(h>0){
                    layer(g,0,y0,0,y0,28,h,sword);
                    layer(g,0,y0,28,y0,28,h,KcaTheme.tint(sword,-1,34));
                }
            }
            case SIMPLE -> {
                int w=CombatRules.fillPixels(left,50);
                g.fill(0,0,52,7,0xff140f1b);
                g.fill(1,1,51,6,0xff3b3041);
                if(w>0){
                    g.fill(1,1,1+w,6,color);
                }
            }
            case BAR -> {
                layer(g,0,0,0,24,74,21,-1);
                int w=CombatRules.fillPixels(left,45);
                if(w>0){
                    layer(g,26,8,76,0,w,5,color);
                    layer(g,26,8,76,6,w,5,-1);
                }
                // Center the 19 opaque glyph pixels on the badge (centroid offset +5/19, -5/19).
                pose.translate(-5f/19f,5f/19f);
                g.blit(RenderPipelines.GUI_TEXTURED,SKILLS,7,7,0f,0f,7,7,7,7,28,21,KcaTheme.tint(color,-1,12));
            }
        }
        pose.popMatrix();
    }

    private static void layer(GuiGraphicsExtractor g,int x,int y,int u,int v,int w,int h,int color){
        g.blit(RenderPipelines.GUI_TEXTURED,GAUGES,x,y,(float)u,(float)v,w,h,w,h,128,48,color);
    }

    private static void drawRange() {
        var cfg=NucleusMod.CONFIG;
        if (!cfg.swipeGuide || !PurplePadClient.hudEnabled() || !SkyBlockDetector.isOnSkyBlock()
                || (cfg.swipeAtTen && !TerrorStacks.fullDominus())) return;
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (p==null || mc.gui.hud.isHidden()) return;
        if (cfg.swipeArmorOnly || cfg.swipeTierRange) {
            if (wearerId!=p.getId() || p.tickCount<checkedAt || p.tickCount-checkedAt>=10) {
                wearerId=p.getId();checkedAt=p.tickCount;
                int pieces=0, boosted=0;
                for (var slot:ARMOR) {
                    String key=id(p.getItemBySlot(slot));
                    if (!CombatRules.crimson(key)) continue;
                    pieces++;
                    if (!key.startsWith("CRIMSON_")) boosted++;
                }
                wearing=pieces>=2;
                upgraded=boosted>=2;
            }
            if (cfg.swipeArmorOnly && !wearing) return;
        }
        var feet=p.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        float radius=CombatRules.radius(cfg.swipeTierRange,wearing,upgraded);
        Gizmos.addGizmo(new SwipeRing(feet.add(0,.045,0),radius,cfg.swipeColor));
    }
}
