package com.nucleus.client;

import dev.purplepad.MenuType;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;

/**
 * Speedrun HUD in Bal-timer style (dark box behind the text): live time +
 * split progress while running, final time when finished, best line
 * underneath. Lines are color-coded by the current split. Hollows-only.
 */
public final class SpeedrunHud implements HudElement {
	public static final SpeedrunHud INSTANCE = new SpeedrunHud();

    private record TimerText(String line1,String line2,String best,String lobby,String counter,
                             int color1,int color2,int width,int lines) {}
    private static TimerText timerText;
    private static String measuredFace;
    private static long refreshAt;
    private static SpeedrunManager.State displayedState;
    private static net.minecraft.client.gui.Font measuredFont;

	private SpeedrunHud() {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker) {
		if (!HollowsDetector.isInCrystalHollows()) {
			return;
		}
		if (JackpotAnimation.cinematicActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		if (client.gui.screen() instanceof MoveHudScreen || client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) {
			return;
		}
        drawTimer(gfx,NucleusMod.SPEEDRUN.speedTimerX,NucleusMod.SPEEDRUN.speedTimerY,timerScale());
    }

    static float timerScale(){
        float scale=NucleusMod.SPEEDRUN.speedTimerScale;
        return scale>=0.5f && scale<=3f?scale:1f;
    }

    static void drawTimer(GuiGraphicsExtractor gfx,int x,int y,float s){
        var client=Minecraft.getInstance();
        SpeedrunManager.State state = SpeedrunManager.state();
		if (state == SpeedrunManager.State.IDLE) {
			return;
		}
        long now=System.nanoTime();
        String face=client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen ? MenuType.face() : null;
        if (!java.util.Objects.equals(face,measuredFace) || state!=displayedState || client.font!=measuredFont || timerText==null || now-refreshAt>=0) {
            measuredFace=face;
            timerText=measureTimer(client,state);
            measuredFont=client.font;
            displayedState=state;
            refreshAt=now+50_000_000L;
        }
        int pad=(int)Math.ceil(3*s);
        x=Math.clamp(x,pad,Math.max(pad,gfx.guiWidth()-pad-(int)Math.ceil(timerText.width*s)));
        y=Math.clamp(y,pad,Math.max(pad,gfx.guiHeight()-pad-(int)Math.ceil(timerText.lines*10*s)));
        paint(gfx,x,y,s,timerText,face!=null);
    }

    private static long sampleTick=-1;
    private static TimerText sample;
    private static String sampleId;
    public static void preview(GuiGraphicsExtractor gfx,int cx,int cy,int width,int height,long elapsed){
        long tick=(elapsed/100)%600;
        var font=Minecraft.getInstance().font;
        var store=NucleusMod.SPEEDRUN;
        String id=store.crystalRoute().get(2).id;
        boolean showLobby=NucleusMod.CONFIG.showLobbyBest;
        if(tick!=sampleTick || sample==null || !id.equals(sampleId) || showLobby!=(sample.lobby!=null)){
            sampleTick=tick;
            sampleId=id;
            String line="Run "+SpeedrunStore.fmt(84000+tick*100)+" (3/5)";
            String split="-> "+store.displayName(id);
            String lobby=showLobby?"Lobby PB 2:37.6":null;
            sample=new TimerText(line,split,"Best 2:25.3",lobby,null,0xffffffff,withFullAlpha(SpeedrunStore.colorOf(id)),
                Math.max(font.width(line),Math.max(font.width(split),font.width("Lobby PB 2:37.6"))),showLobby?4:3);
        }
        int h=sample.lines*10-1;
        float scale=Math.min(timerScale(),Math.min(width/(float)(sample.width+6),height/(float)(h+6)));
        paint(gfx,Math.round(cx-sample.width*scale/2),Math.round(cy-h*scale/2),scale,sample,false);
    }

    private static void paint(GuiGraphicsExtractor gfx,int x,int y,float s,TimerText text,boolean inventory){
        int pad = 3;
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate((float) x, (float) y);
		pose.scale(s, s);
		try {
			HudTint.backdrop(gfx, -pad, -pad, text.width + pad, text.lines * 10 - 1 + pad);
			timerLine(gfx,inventory,text.line1, 0, 0, text.color1, true);
			int yy = 10;
			if (text.line2 != null) {
				timerLine(gfx,inventory,text.line2, 0, yy, text.color2, true);
				yy += 10;
			}
			if (text.best != null) {
				timerLine(gfx,inventory,text.best, 0, yy, 0xFFFFD700, true);yy+=10;
			}
            if(text.lobby!=null){timerLine(gfx,inventory,text.lobby,0,yy,0xFF85E4DE,true);yy+=10;}
            if(text.counter!=null){timerLine(gfx,inventory,text.counter,0,yy,0xFFE1CDCD,true);}

		} finally {
			pose.popMatrix();
		}
	}

    private static void timerLine(GuiGraphicsExtractor g,boolean inventory,String text,int x,int y,int color,boolean shadow){
        if(inventory)MenuType.inventory(g,text,x,y,color,shadow);
        else g.text(Minecraft.getInstance().font,text,x,y,color,shadow);
    }
    private static int timerWidth(Minecraft client,String line){
        return measuredFace==null ? client.font.width(line) : MenuType.inventoryWidth(line);
    }

    private static TimerText measureTimer(Minecraft client, SpeedrunManager.State state) {
		String line1;
		String line2 = null;
		int color1 = 0xFFFFFFFF;
		int color2 = 0xFFAAAAAA;
		if (state == SpeedrunManager.State.RUNNING) {
			String head = SpeedrunManager.currentHead();
			String headName = head == null ? "Place all crystals" : NucleusMod.SPEEDRUN.displayName(head);
			int headColor = head == null ? 0xFFFFFFFF : withFullAlpha(SpeedrunStore.colorOf(head));
			line1 = "Run " + SpeedrunStore.fmt(SpeedrunManager.liveMs())
				+ " (" + SpeedrunManager.splitIdx() + "/" + SpeedrunManager.splitCount() + ")"
				+ (SpeedrunManager.manuallyPaused() ? " [Paused]" : SpeedrunManager.afkPaused() ? " [AFK]" : "");
			line2 = SpeedrunManager.learning() ? "Recording route " + SpeedrunManager.pickups() + "/5" : "-> " + headName;
			color1 = 0xFFFFFFFF;
			color2 = headColor;
		} else {
			line1 = "Run " + SpeedrunStore.fmt(SpeedrunManager.finishedTotalMs()) + " done!";
			color1 = 0xFF55FF55;
		}

		String best = null;
		long bestMs = NucleusMod.SPEEDRUN.bestTotalMs;
		if (bestMs >= 0) {
			best = "Best " + SpeedrunStore.fmt(bestMs);
		}

		int w1 = timerWidth(client,line1);
		int w2 = line2 == null ? 0 : timerWidth(client,line2);
		int wb = best == null ? 0 : timerWidth(client,best);
		int wmax = Math.max(w1, Math.max(w2, wb));
		int lines = 1 + (line2 == null ? 0 : 1) + (best == null ? 0 : 1);
		String counter=NucleusMod.CONFIG.showRunCounter?SpeedrunManager.counter():null;

        if(counter!=null){wmax=Math.max(wmax,timerWidth(client,counter));lines++;}

        String lobby=lobbyLine();
        if(lobby!=null){wmax=Math.max(wmax,timerWidth(client,lobby));lines++;}
        return new TimerText(line1,line2,best,lobby,counter,color1,color2,wmax,lines);
    }

    static String lobbyLine(){
        long time=NucleusMod.SPEEDRUN.lobbyRecords.time();
        return NucleusMod.CONFIG.showLobbyBest && time>=0 ? "Lobby PB "+SpeedrunStore.fmt(time) : null;
    }

	static void drawCrystals(GuiGraphicsExtractor gfx) {
        var cfg=NucleusMod.CONFIG;
        if(!cfg.kcaEnabled || !cfg.showGameplayHud || !cfg.showCrystalChecklist ||
            SpeedrunManager.state()==SpeedrunManager.State.IDLE || !HollowsDetector.isInCrystalHollows() ||
            JackpotAnimation.cinematicActive() || Minecraft.getInstance().gui.screen() instanceof MoveHudScreen)return;
        var client=Minecraft.getInstance();
        float scale=cfg.crystalHudScale;
        String line=cfg.crystalLayout != com.nucleus.NucleusConfig.CrystalLayout.COMPACT?null:CrystalTracker.checklist();
        boolean inventory=inInventory();
        int width=line==null?CrystalTracker.iconWidth(client.font):inventory?MenuType.inventoryWidth(line):client.font.width(line);
        int height=line==null?CrystalTracker.iconHeight():12;
        int pad=(int)Math.ceil(3*scale);
        int x=Math.clamp(cfg.crystalHudX,pad,Math.max(pad,gfx.guiWidth()-pad-(int)Math.ceil(width*scale)));
        int y=Math.clamp(cfg.crystalHudY,pad,Math.max(pad,gfx.guiHeight()-pad-(int)Math.ceil(height*scale)));
        if(line==null)CrystalTracker.drawIcons(gfx,x,y,scale,width);
        else drawLine(gfx,line,x,y,scale,0xFFFFFFFF,width,inventory);
    }
    static void drawToolSets(GuiGraphicsExtractor g) {
        var cfg = NucleusMod.CONFIG;
        var screen = Minecraft.getInstance().gui.screen();
        if (!cfg.kcaEnabled || !cfg.showGameplayHud || !cfg.showToolSets || !HollowsDetector.isInCrystalHollows()
            || JackpotAnimation.cinematicActive() || screen instanceof MoveHudScreen
            || screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) return;
        String label = NucleusMod.SPEEDRUN.toolSetLabel();
        int width=Minecraft.getInstance().font.width(label);
        int x = Math.clamp(cfg.toolHudX,3,Math.max(3,g.guiWidth()-3-(int)Math.ceil(width*cfg.toolHudScale)));
        int y = Math.clamp(cfg.toolHudY,3,Math.max(3,g.guiHeight()-3-(int)Math.ceil(12*cfg.toolHudScale)));
        drawHudLine(g,label,x,y,cfg.toolHudScale,0xFFFFD6AE,width);
    }
    static boolean inInventory(){
        return Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
    }
    static void drawGoal(GuiGraphicsExtractor gfx){
        var cfg=NucleusMod.CONFIG;
        if(!cfg.kcaEnabled || !cfg.showGameplayHud || !cfg.showRunGoal || !HollowsDetector.isInCrystalHollows() || JackpotAnimation.cinematicActive() || Minecraft.getInstance().gui.screen() instanceof MoveHudScreen)return;
        var store=NucleusMod.SPEEDRUN;
        int color=store.displayedRuns()>=store.runGoal?0xFF88EE99:0xFFFFD6AE;
        if(inInventory())inventoryLine(gfx,store.goalLabel(),cfg.runGoalX,cfg.runGoalY,cfg.runGoalScale,color);
        else drawHudLine(gfx,store.goalLabel(),cfg.runGoalX,cfg.runGoalY,cfg.runGoalScale,color);
    }
    static void drawHudLine(GuiGraphicsExtractor gfx,String text,int x,int y,float scale,int color){
        drawHudLine(gfx,text,x,y,scale,color,Minecraft.getInstance().font.width(text));
    }
    static void inventoryLine(GuiGraphicsExtractor gfx,String text,int x,int y,float scale,int color){
        drawLine(gfx,text,x,y,scale,color,MenuType.inventoryWidth(text),true);
    }
    static void drawHudLine(GuiGraphicsExtractor gfx,String text,int x,int y,float scale,int color,int width){
        drawLine(gfx,text,x,y,scale,color,width,false);
    }
    private static void drawLine(GuiGraphicsExtractor gfx,String text,int x,int y,float scale,int color,int width,boolean inventory){
        var pose=gfx.pose();
        pose.pushMatrix();
        try{
            pose.translate(x,y);
            pose.scale(scale,scale);
            HudTint.backdrop(gfx,-3,-3,width+3,12);
            timerLine(gfx,inventory,text,0,0,color,true);
        }finally{pose.popMatrix();}
    }

    private static int withFullAlpha(int rgb) {
		return 0xFF000000 | (rgb & 0x00FFFFFF);
	}
}
