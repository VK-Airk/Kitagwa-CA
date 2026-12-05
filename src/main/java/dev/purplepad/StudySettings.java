package dev.purplepad;

import com.nucleus.NucleusConfig;
import com.nucleus.NucleusMod;
import com.nucleus.client.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Native settings sheets using the proportions, rows and section tabs of the design study. */
final class StudySettings extends Screen {
    private static final int PAPER=0xff2d2430, LINE=0xff553e50, TYPE=0xfff5e9f1, DIM=0xffc9b5c4, PINK=0xffeda1c1;
    private final BrowseDetail window;
    final String section;
    private final Identifier heading;
    private final NucleusConfig cfg=NucleusMod.CONFIG;
    private final List<Row> rows=new ArrayList<>();
    private int tab, nextY, rowRight;
    private int floorIndex=7,pressX,pressY;
    private long pressedAt;
    private String[] choices;
    private Consumer<Integer> choose;
    private String choiceTitle;
    private boolean volumeDirty;
    private String sample="",sampleNote="";
    private TimerConfig padPreview;
    private final long sampleStart=System.nanoTime();
    boolean dismissChoices(){
        if(choices==null)return false;
        choices=null;rebuildWidgets();return true;
    }
    private List<String> report=List.of();
    private int reportWidth;
    private record Row(String name,String detail,int y){}
    private static final List<String> PAGES=List.of("Reward animations","Secrets and rooms","Waypoints","Speedruns","Appearance","Gameplay","Crystal checklist","Tool finder","Timer and stopwatch","HUD & alerts","NPC highlights","Sounds","Themes and effects","Damage numbers","Purple Pad Timer","Item rarity backgrounds","Dungeon records");
    static StudySettings create(BrowseDetail w,String name){
        if(!PAGES.contains(name))return null;
        return new StudySettings(w,name);
    }
    private StudySettings(BrowseDetail w,String name){
        super(Component.literal(name));window=w;section=name;
        heading=Identifier.fromNamespaceAndPath("kca","textures/gui/headings/"+name.toLowerCase(Locale.ROOT).replace("&","and").replace(' ','_')+".png");
    }
    private void button(String accessible,int x,int y,int w,int h,Runnable action,Painter paint){
        addRenderableWidget(new Button(x,y,w,h,Component.literal(accessible),b->{pressX=b.getX();pressY=b.getY();pressedAt=System.nanoTime();action.run();},l->l.get()){
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
                float t=pressX==getX() && pressY==getY()?Math.min(1,(System.nanoTime()-pressedAt)/150_000_000f):1;
                if(t<1){g.pose().pushMatrix();g.pose().translate(0,(1-t)*(1-t)*1.5f);}
                paint.draw(g,getX(),getY(),isHoveredOrFocused());
                if(t<1)g.pose().popMatrix();
            }
        });
    }
    @FunctionalInterface interface Painter{void draw(GuiGraphicsExtractor g,int x,int y,boolean hover);}
    private void control(String name,String value,int x,int y,int w,boolean dropdown,Runnable action){
        button(name,x,y,w,20,action,(g,l,t,hot)->{
            KcaMenu.round(g,l+1,t+2,w,20,3,0x89100812);KcaMenu.round(g,l,t,w,20,2,hot?PINK:0xff795e72);KcaMenu.round(g,l+1,t+1,w-2,18,1,hot?0xff51394a:PAPER);
            MenuType.center(g,value,l+w/2-5,t+5,9.5f,TYPE);
            chevron(g,l+w-10,t+10,dropdown);
        });
    }
    private static void chevron(GuiGraphicsExtractor g,int x,int y,boolean down){
        var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.rotate(down?(float)Math.PI/2:0);
        pose.rotate((float)Math.PI/4);g.fill(-4,-1,1,1,0xffebd7e4);pose.rotate(-(float)Math.PI/2);g.fill(-4,-1,1,1,0xffebd7e4);pose.popMatrix();
    }
    private int row(String name,String description,int controls){
        int y=nextY;rows.add(new Row(MenuType.fit(name,rowRight-26-controls,10.5f),MenuType.fit(description,rowRight-26-controls,8.1f),y));nextY+=34;return y;
    }
    private void toggle(String name,String description,boolean on,Consumer<Boolean> setter){
        int y=row(name,description,name.equals("Legacy 3D reward")?100:29),w=27;
        button(name,rowRight-w,y+5,w,22,()->{setter.accept(!on);cfg.save();rebuildWidgets();},(g,l,t,hot)->{
            if(!cfg.pillMenuSwitches){DiamondControl.marker(g,l+w/2,t+11,7,hot?TYPE:PINK,on?1:0,true);return;}
            KcaMenu.round(g,l+2,t+5,23,12,6,on?PINK:0xff574859);
            KcaMenu.round(g,l+(on?14:4),t+7,8,8,4,on?0xff302030:0xffc8b8c9);
        });
    }
    private void action(String name,String desc,String text,Runnable action){
        int y=row(name,desc,96);control(name,text,rowRight-91,y+6,91,false,action);
    }
    private void select(String name,String desc,String value,String[] values,Consumer<Integer> setter){
        int y=row(name,desc,103);
        control(name,value,rowRight-100,y+6,100,true,()->{choices=values;choose=setter;choiceTitle=name;rebuildWidgets();});
    }
    private <E extends Enum<E>> void selectEnum(String name,String desc,E value,E[] options,Consumer<E> setter){
        select(name,desc,value.toString(),Arrays.stream(options).map(Object::toString).toArray(String[]::new),i->setter.accept(options[i]));
    }
    private void tabs(String... labels){
        int x=19;
        for(int i=0;i<labels.length;i++){
            int index=i,w=(int)Math.ceil(MenuType.width(labels[i],10))+15;
            button(labels[i],x,38,w,20,()->{
                if(section.equals("Speedruns") && index!=0){minecraft.gui.setScreen(new RunHistoryScreen(window,index==1));return;}
                tab=index;rebuildWidgets();
            },(g,l,t,hot)->{
                MenuType.center(g,labels[index],l+w/2,t+4,10,index==tab?TYPE:hot?PINK:DIM);
                if(index==tab)g.fill(l,t+17,l+w,t+19,PINK);
            });
            x+=w+2;
        }
        nextY=59;
    }
    void flushVolume(){if(volumeDirty){volumeDirty=false;cfg.save();}}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){
        boolean used=super.mouseReleased(e);flushVolume();return used;
    }
    private void choices(){
        int w=Math.min(205,width-16),h=(choices.length+1)*23+10,x=(width-w)/2,y=Math.max(1,(height-h)/2);
        for(int i=0;i<choices.length;i++){
            int idx=i;String label=choices[i];
            button(label,x+5,y+25+i*23,w-10,21,()->{
                var setter=choose;choices=null;setter.accept(idx);cfg.save();rebuildWidgets();
            },(g,l,t,hot)->{if(hot)KcaMenu.round(g,l,t,w-10,21,2,0xff55394d);MenuType.draw(g,label,l+7,t+5,10,TYPE);});
        }
        button("Close choices",x+w-23,y+2,21,20,()->{choices=null;rebuildWidgets();},(g,l,t,hot)->MenuType.draw(g,"×",l+7,t+3,12,PINK));
    }
    private record GemRow(NucleusConfig.Gem gem,int y){}
    private final List<GemRow> gems=new ArrayList<>();
    private void arrow(String name,int x,int y,boolean up,Runnable action){
        button(name,x,y,24,21,action,(g,l,t,hot)->{
            var p=g.pose();p.pushMatrix();p.translate(l+12,t+10);p.rotate(up?(float)Math.PI:0);
            g.blit(ARROW,-5,-4,5,4,0,1,0,1);p.popMatrix();
        });
    }
    private static final Identifier ARROW=DiamondControl.texture("down");
    private void full(String caption){action(caption,"", "Open",()->window.openEditor(-1));}
    private void advanced(String label,String desc,int sub){action(label,desc,"Open",()->window.openEditor(sub));}
    private void rewards(){
        tabs("Reveal & style","Drops","Timing","Sounds");
        if(tab==0){
            selectEnum("Ending","How the final prize is revealed.",cfg.rewardReveal,NucleusConfig.Reveal.values(),v->cfg.rewardReveal=v);
            toggle("Near misses","Pull the next item into view before the prize lands.",cfg.nearMiss,v->cfg.nearMiss=v);
            int y=nextY;
            toggle("Legacy 3D reward","Use the item model for the final reveal.",cfg.legacyRewardPopup,v->{cfg.legacyRewardPopup=v;if(v)openModel();});
            control("Preview  ›","Preview",rowRight-94,y+6,59,false,this::openModel);
            toggle("Spin 2D rewards","Rotate flat rewards when they land.",cfg.spin2dRewards,v->cfg.spin2dRewards=v);
            selectEnum("Animation","Choose the game that plays before the reward.",cfg.selectedGame(),NucleusConfig.PLAYABLE,v->cfg.gambleGame=v);
            selectEnum("Prism colors","Palette for the prism wheel.",cfg.wheelPalette,NucleusConfig.WheelPalette.values(),v->cfg.wheelPalette=v);
            toggle("Wheel sparkles","Show particles around the wheel.",cfg.wheelSparkles,v->cfg.wheelSparkles=v);
            advanced("Wheel and vault settings","Pointers, roll styles, vault trails and lock effects.",5);
        }else if(tab==1){
            toggle("Reward animations","Play the reveal when a drop lands.",cfg.jackpotEnabled,v->cfg.jackpotEnabled=v);
            advanced("Drop rules","Choose which animation each reward uses.",8);
            advanced("Drop titles","Edit the value tiers and Jade Dye title.",2);
            advanced("Test a reward","Choose a drop and play its animation.",0);
        }else if(tab==2){
            toggle("Wheel opening","Play the opening sequence.",cfg.wheelOpening,v->cfg.wheelOpening=v);
            advanced("Animation speeds","Set opening, wheel and reveal speed.",4);
            advanced("Random rotation","Choose the games in the rotation.",9);
        }else{
            toggle("Vault lock sounds","Play the lock sounds during a vault reveal.",cfg.vaultLockSounds,v->cfg.vaultLockSounds=v);
            advanced("Animation audio","Adjust the mix and select win and loss sounds.",0);
            action("Sound mixer","Sound packs, triggers and volume.","Open",()->window.openNucleusSection(KcaNucleusSettings.Tab.SOUNDS));
        }
    }
    private void openModel(){minecraft.gui.setScreen(new RewardRotationScreen(window));}
    private void page(){
        nextY=44;rowRight=width-22;
        if(section.equals("Reward animations")){rewards();return;}
        if(section.equals("Secrets and rooms")){
            rowRight=(int)(width*.56);
            toggle("Secrets HUD","Show room and secret counts during a run.",RunStats.hud,v->RunStats.options(v,RunStats.chat));
            String[] modes={"Off","Local","Party chat"};select("Run report","Where the report appears.",modes[!RunStats.chat?0:RunStats.shareRows?2:1],modes,i->{RunStats.shareRows=i==2;RunStats.options(RunStats.hud,i!=0);});
            action("Secrets message","Customize the report text.","Edit text",()->minecraft.gui.setScreen(new SecretMessageScreen(window)));
            if(RunStats.hud){
                report=RunHudEditor.sample();reportWidth=report.stream().mapToInt(font::width).max().orElse(0)+(RunStats.simple?2:12);
            }
            full("Counter settings");sample=RunStats.hud?"9 secrets   ·   3–5 rooms":"HUD hidden";sampleNote="Sample dungeon run";
        }else if(section.equals("Speedruns")){
            tabs("Timer","Personal best","Run history");
            rowRight=(int)(width*.56);
            toggle("Track Nucleus runs","Time your Nucleus runs.",cfg.speedrunEnabled,v->{cfg.speedrunEnabled=v;if(!v)SpeedrunManager.onLeave();});
            toggle("Safe mode","Restrict warps during a run.",cfg.safeMode,v->cfg.safeMode=v);
            toggle("Automatic safe mode","Enable warp protection after several runs in one lobby.",cfg.autoSafeMode,v->cfg.autoSafeMode=v);
            toggle("Lobby summary","Print a summary when you leave after two or more runs.",cfg.lobbySummary,v->cfg.lobbySummary=v);
            full("Timer offset and split settings");sample=cfg.speedrunEnabled?"02:37.6   ·   5 / 5 crystals":"HUD hidden";sampleNote="Sample Nucleus run";
        }else if(section.equals("Waypoints")){
            rowRight=(int)(width*.56);
            toggle("Automatic placement","Use both Door Guardians.",cfg.templeAutoPlace,v->cfg.templeAutoPlace=v);
            toggle("Waypoint names","Show names over markers.",cfg.waypointText,v->cfg.waypointText=v);
            toggle("Link lines","Connect the three temple markers.",cfg.templeLinkLines,v->cfg.templeLinkLines=v);
            action("NPC highlights","Mark NPCs and manage saved locations.","Open",()->window.mapOpen(0,"NPC highlights"));
            full("Waypoint settings");sample="Jungle Temple   ·   84 m";sampleNote="Sample world marker";
        }else if(section.equals("Appearance")){
            select("Menu typeface","Choose a type style for menu controls.",MenuType.face(),MenuType.FACES,MenuType::chooseFace);
            toggle("Marin on the home ribbon","Use the Kuudra portrait in place of the rotating gallery.",cfg.marinHome,v->cfg.marinHome=v);
            toggle("Menu background","Show the themed background inside the window.",cfg.menuBackground,v->cfg.menuBackground=v);
            toggle("Diamond switches","Fill the diamond when a setting is enabled.",!cfg.pillMenuSwitches,v->cfg.pillMenuSwitches=!v);
            int[] colors={0xfff5c581,0xffefa7c7,0xffa8dace,0xffb9b0ea,0xffabc9ed};String[] names={"Gold","Rose","Mint","Lavender","Blue"};
            int i=0;while(i<colors.length && cfg.navigationAccent!=colors[i])i++;
            int[] speeds={50,75,100,150,200};
            String[] speedNames={"0.5×","0.75×","1×","1.5×","2×"};
            int speedIndex=java.util.Arrays.binarySearch(speeds,cfg.menuMotionPercent);
            select("Menu animation speed","Adjust map and section navigation.",speedIndex<0?cfg.menuMotionPercent+"%":speedNames[speedIndex],
                speedNames,n->cfg.menuMotionPercent=speeds[n]);
            select("Selection highlight","Color for selected and hovered diamonds.",i==colors.length?"Custom":names[i],names,n->cfg.navigationAccent=colors[n]);
            full("Theme and effect settings");
        }else if(section.equals("Damage numbers")){
            rowRight=(int)(width*.56);
            toggle("Damage numbers","Show floating hit numbers in SkyBlock.",cfg.showDamageSplashes,v->cfg.showDamageSplashes=v);
            if(cfg.showDamageSplashes){
                toggle("Compact numbers","Shorten thousands and millions.",cfg.compactDamageNumbers,v->cfg.compactDamageNumbers=v);
                if(cfg.compactDamageNumbers){
                    select("Precision","Number of significant figures.",Integer.toString(DamageNumbers.figures(cfg)),new String[]{"1","2","3","4"},i->cfg.damageSignificantFigures=i+1);
                    toggle("Hit symbols","Keep the critical-hit and damage symbols.",cfg.showDamageSymbols,v->cfg.showDamageSymbols=v);
                    toggle("Lowercase units","Use k, m and b.",cfg.lowercaseDamageUnits,v->cfg.lowercaseDamageUnits=v);
                    selectEnum("Color","Color of the damage number.",DamageNumbers.color(cfg),NucleusConfig.DamageColor.values(),v->cfg.damageColor=v);
                }
            }
            var formatted=DamageNumbers.format(Component.literal("✧1,257,400✧"),cfg);
            sample=cfg.showDamageSplashes?(formatted==null?"✧1,257,400✧":formatted.getString()):"Damage numbers hidden";sampleNote="Sample critical hit";
        }else if(section.equals("Purple Pad Timer")){
            rowRight=(int)(width*.56);
            var timer=PurplePadClient.timerConfig();padPreview=timer;
            toggle("Show boss countdown","Show the countdown during the boss fight.",timer.enabled,v->window.editTimer(t->t.enabled=v));
            toggle("Text shadow","Add a shadow behind the countdown.",timer.shadow,v->window.editTimer(t->t.shadow=v));
            HudStyle[] styles=HudStyle.values();
            select("HUD style","Choose the countdown backdrop.",timer.style().label,Arrays.stream(styles).map(style->style.label).toArray(String[]::new),
                i->window.editTimer(t->t.setStyle(styles[i])));
            action("Position and size","Place the timer on your HUD.","Move timer",()->PurplePadClient.openTimer(window));
            full("Timer color");sample=timer.enabled?"Purple pad   ·   4.2 s":"Timer hidden";sampleNote="Sample countdown";
        }else if(section.equals("Item rarity backgrounds")){
            toggle("Rarity backgrounds","Color slots using the item's rarity.",cfg.rarityBackgrounds,v->cfg.rarityBackgrounds=v);
            toggle("Storage slots","Show rarity in containers.",cfg.rarityStorage,v->cfg.rarityStorage=v);
            toggle("Hotbar slots","Show rarity on your hotbar.",cfg.rarityHotbar,v->cfg.rarityHotbar=v);
            full("Tier colors and per-item styles");
        }else if(section.equals("Dungeon records")){
            String[] floors={"Entrance","F1","F2","F3","F4","F5","F6","F7","M1","M2","M3","M4","M5","M6","M7"};
            select("Floor","Floor to look up.",floors[floorIndex],floors,i->floorIndex=i);
            action("Fastest splits","Show the best recorded segments for this floor.","Show splits",()->{
                minecraft.gui.setScreen(null);DungeonRecords.best(floorIndex==0?"E":floors[floorIndex],minecraft.gui.hud.getChat()::addClientSystemMessage);
            });
            action("Account records","Look up personal bests for your active profile.","Scan records",()->{
                minecraft.gui.setScreen(null);DungeonRecords.scan(minecraft.gui.hud.getChat()::addClientSystemMessage);
            });
        }else if(section.equals("Gameplay")){
            toggle("Game HUD","Show KCA overlays in game.",cfg.showGameplayHud,v->cfg.showGameplayHud=v);
            toggle("Quiet chat","Reduce KCA chat output.",cfg.quietChat,v->cfg.quietChat=v);
            toggle("Ubik reminder","Remind you when Split or Steal is ready.",cfg.ubikReminder,v->cfg.ubikReminder=v);
            full("Gameplay settings");
        }else if(section.equals("Timer and stopwatch")){
            rowRight=(int)(width*.56);
            toggle("Clock HUD","Show the active timer or stopwatch.",cfg.clockHud,v->cfg.clockHud=v);
            toggle("Ubik HUD","Show the Split or Steal cooldown.",cfg.ubikHud,v->cfg.ubikHud=v);
            full("Manage clocks");sample=cfg.clockHud?"Stopwatch   ·   00:42.8":"HUD hidden";sampleNote="Sample timer";
        }else if(section.equals("Crystal checklist")){
            rowRight=(int)(width*.56);toggle("Show collected crystals","Show the crystals in your HUD.",cfg.showCrystalChecklist,v->cfg.showCrystalChecklist=v);
            var layouts=NucleusConfig.CrystalLayout.values();
            select("HUD layout","Arrange crystal names and icons.",cfg.crystalLayout.label,Arrays.stream(layouts).map(e->e.label).toArray(String[]::new),i->cfg.crystalLayout=layouts[i]);
            for(int i=0;i<cfg.crystalOrder.size();i++){
                var gem=cfg.crystalOrder.get(i);int index=i;
                int y=row("", "",70);
                gems.add(new GemRow(gem,y));
                if(i>0)arrow("Move "+gem.label+" up",rowRight-52,y+6,true,()->{cfg.moveCrystal(index,index-1);rebuildWidgets();});
                if(i+1<cfg.crystalOrder.size())arrow("Move "+gem.label+" down",rowRight-25,y+6,false,()->{cfg.moveCrystal(index,index+1);rebuildWidgets();});
            }
            sample=cfg.showCrystalChecklist?CrystalTracker.sampleChecklist():"HUD hidden";sampleNote="Sample Crystal Hollows run";
        }else if(section.equals("HUD & alerts")){
            rowRight=(int)(width*.56);
            tabs("HUD","Alerts","Party messages");
            if(tab==0){
                sample=cfg.balTimerEnabled?"Bal respawn   ·   04:32":cfg.lobbyDayEnabled?"Crystal Hollows   ·   Day 6":cfg.showStash?"Stash   ·   12 items":"HUD sample hidden";
                sampleNote="Sample Crystal Hollows HUD";
                toggle("Crystal Hollows map","Show your position and discovered landmarks.",cfg.hollowsMap,v->cfg.hollowsMap=v);
                action("Map layers","Choose which markers appear.","Edit layers",()->minecraft.gui.setScreen(new HollowsMapSettings(window)));
                toggle("Stash HUD","Show the latest server-reported stash counts.",cfg.showStash,v->cfg.showStash=v);
                toggle("Only in Crystal Hollows","Limit the stash overlay to the Hollows.",cfg.stashHollowsOnly,v->cfg.stashHollowsOnly=v);
                var modes=NucleusConfig.StashCounts.values();select("Stash counts","Choose which totals to display.",cfg.stashCounts.label,Arrays.stream(modes).map(e->e.label).toArray(String[]::new),i->cfg.stashCounts=modes[i]);
                toggle("Tool sets","Show collected Divan tools.",cfg.showToolSets,v->cfg.showToolSets=v);
                toggle("Bal timer","Show the Bal respawn timer.",cfg.balTimerEnabled,v->cfg.balTimerEnabled=v);
                toggle("Lobby day","Show the current Hollows lobby day.",cfg.lobbyDayEnabled,v->cfg.lobbyDayEnabled=v);
                toggle("Terror stacks","Show Terror armor stacks.",cfg.terrorStacksEnabled,v->cfg.terrorStacksEnabled=v);
            }else if(tab==1){
                sample=cfg.petAlertEnabled?"Check your active pet":"Pet warning hidden";sampleNote="Sample alert";
                toggle("Wrong pet","Warn when your active pet differs from the expected pet.",cfg.petAlertEnabled,v->cfg.petAlertEnabled=v);
                toggle("Low tools","Warn before your scavenged tools run out.",cfg.lowToolsAlertEnabled,v->cfg.lowToolsAlertEnabled=v);
                toggle("Check Mole","Include the active pet in the tool reminder.",cfg.moleToolReminder,v->cfg.moleToolReminder=v);
                toggle("Old or revisited lobby","Warn when joining an old or familiar Hollows lobby.",cfg.badLobbyAlertEnabled,v->cfg.badLobbyAlertEnabled=v);
                full("Alert positions and options");
            }else{
                sample=cfg.balPartyAlert?"Party   ·   Arrived at Bal":"Bal message disabled";sampleNote="Sample party message";
                toggle("Bal arrival","Announce your arrival in Khazad-dûm.",cfg.balPartyAlert,v->cfg.balPartyAlert=v);
                toggle("Rare drops","Announce rare drops to the party.",cfg.rarePartyAlert,v->cfg.rarePartyAlert=v);
                full("Edit party messages");
            }
        }else if(section.equals("NPC highlights")){
            toggle("Highlight NPCs","Mark Yolkar, Professor Robot, Keepers and Door Guardians.",cfg.mobHighlightEnabled,v->cfg.mobHighlightEnabled=v);
            action("Recorded locations","Remove all saved NPC markers.","Clear markers",MobMarkers::clear);
        }else if(section.equals("Sounds")){
            tabs("Objectives","Triggers");
            if(tab==0){
                toggle("Objective sounds","Play audio for enabled triggers.",cfg.objectiveSoundOn,v->cfg.objectiveSoundOn=v);
                int y=row("Objective volume","Applies to all objective cues.",144);addRenderableWidget(new IntSlider(rowRight-136,y+6,136,"",0,200,cfg.objectiveSoundVolume,"%",n->{cfg.objectiveSoundVolume=n;volumeDirty=true;}));
                full("Sound packs and mixer");
            }else{
                toggle("Crystal found","Play when the crystal counter increases.",cfg.soundCrystal,v->cfg.soundCrystal=v);
                toggle("Crystal placed","Play when a crystal is placed.",cfg.soundPlace,v->cfg.soundPlace=v);
                toggle("Scavenged tool","Play for a collected Divan tool.",cfg.soundTool,v->cfg.soundTool=v);
                toggle("Bal","Play the Bal cue.",cfg.soundBal,v->cfg.soundBal=v);
                toggle("Yolkar","Play the Yolkar cue.",cfg.soundYolkar,v->cfg.soundYolkar=v);
                toggle("Jungle key","Play the Jungle Key cue.",cfg.soundKey,v->cfg.soundKey=v);
                toggle("Apparatus","Play the Apparatus cue.",cfg.soundApparatus,v->cfg.soundApparatus=v);
                toggle("Treasure chest","Play the chest cue.",cfg.soundChest,v->cfg.soundChest=v);
            }
        }else if(section.equals("Themes and effects")){
            tabs("Theme","Effects");
            if(tab==0)for(var theme:NucleusTheme.THEMES){
                int y=row(theme.name(),theme.desc(),120);
                boolean available=NucleusTheme.unlocked(theme),active=theme==NucleusTheme.current();
                var handle=new Button(rowRight-110,y+3,110,26,Component.literal(theme.name()),b->{NucleusTheme.select(theme);rebuildWidgets();},l->l.get()){
                    @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float t){
                        int x=getX(),cy=getY()+13;
                        for(int i=0;i<3;i++)DiamondControl.marker(g,x+6+i*9,cy,4,0xff000000|theme.bands()[i%theme.bands().length],1,true);
                        if(available)DiamondControl.marker(g,x+99,cy,7,PINK,active?1:0,true);
                        else MenuType.draw(g,theme.unlockPct()+"% required",x+39,cy-4,8,DIM);
                    }
                };handle.active=available;addRenderableWidget(handle);
            }else{
                toggle("Seasonal effects","Show snow and other seasonal touches.",cfg.seasonalEffects,v->cfg.seasonalEffects=v);
                toggle("Themed reward effects","Use theme colors and particles during reward animations.",cfg.themedWheelFx,v->cfg.themedWheelFx=v);
            }
        }else{
            rowRight=(int)(width*.56);toggle("Scavenged tools","Track your collected tools.",cfg.scavengerEnabled,v->cfg.scavengerEnabled=v);
            toggle("Sets per hour","Show collection rate in complete sets.",cfg.scavengerSetsPerHour,v->cfg.scavengerSetsPerHour=v);
            full("Tool finder settings");sample="Treasure chest   ·   12 m";sampleNote="Sample world marker";
        }
    }
    @Override protected void init(){
        gems.clear();rows.clear();report=List.of();sample="";sampleNote="";
        if(choices!=null){choices();return;}
        page();
    }
    int neededHeight(){return choices==null?nextY+8:Math.max(nextY+8,(choices.length+1)*23+12);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(choices!=null){
            int w=Math.min(205,width-16),h=(choices.length+1)*23+10,x=(width-w)/2,y=Math.max(1,(height-h)/2);
            g.fill(0,0,width,height,0x99150f19);KcaMenu.round(g,x,y,w,h,3,PAPER);MenuType.draw(g,choiceTitle,x+10,y+6,11,PINK);
        }else{
            int left=19;
            if(!MenuType.face().equals("Book serif"))MenuType.draw(g,section,left,13,19,TYPE);
            else g.blit(heading,left,13,left+216,39,0,1,0,1);
            for(var r:rows){
                g.fill(left,r.y,rowRight,r.y+1,LINE);
                MenuType.draw(g,r.name,left+1,r.y+(r.detail.isEmpty()?12:6),10.5f,TYPE);
                if(!r.detail.isEmpty())MenuType.draw(g,r.detail,left+1,r.y+19,8.1f,DIM);
            }
            for(var row:gems){
                CrystalTracker.menuIcon(g,row.gem,20,row.y+8,17);
                MenuType.draw(g,row.gem.label,44,row.y+11,10.5f,TYPE);
            }
            if(!sample.isEmpty()){
                int x=rowRight+16,y=46,w=width-x-19;
                int panel=Math.max(84,height-y-12);
                KcaMenu.round(g,x+2,y+3,w,panel,4,0x86130e16);
                KcaMenu.round(g,x,y,w,panel,3,LINE);KcaMenu.round(g,x+1,y+1,w-2,panel-2,2,0xff302634);
                MenuType.draw(g,"HUD preview",x+11,y+9,11,TYPE);
                int top=y+29,bottom=y+panel-25,mid=(top+bottom)/2;
                KcaMenu.round(g,x+9,top,w-18,bottom-top,2,0xff211a26);
                int inset=x+10;
                for(int gx=inset+12;gx<x+w-10;gx+=12)g.fill(gx,top+1,gx+1,bottom-1,0x506c586c);
                for(int gy=top+12;gy<bottom-1;gy+=12)g.fill(inset,gy,x+w-10,gy+1,0x506c586c);
                if(padPreview!=null && padPreview.enabled){
                    int ticks=TimerState.DURATION-(int)(((System.nanoTime()-sampleStart)/50_000_000L)%(TimerState.DURATION+1));
                    float bw=TimerHudRenderer.baseWidth(font,padPreview),bh=TimerHudRenderer.baseHeight(font,padPreview);
                    float scale=Math.min(padPreview.scale,Math.min((w-30f)/bw,(bottom-top-8f)/bh));
                    TimerHudRenderer.draw(g,font,padPreview,PurplePadClient.label(ticks),x+(w-bw*scale)/2,mid-bh*scale/2,scale);
                }else if(section.equals("Speedruns") && cfg.speedrunEnabled){
                    SpeedrunHud.preview(g,x+w/2,mid,w-30,bottom-top-8,(System.nanoTime()-sampleStart)/1_000_000L);
                }else if(!report.isEmpty()){
                    int rh=report.size()*(font.lineHeight+1)+(RunStats.simple?0:8);
                    float scale=Math.min(1.5f,Math.min((w-28f)/reportWidth,(bottom-top-8f)/rh));
                    int rw=Math.round(reportWidth*scale),hh=Math.round(rh*scale);
                    RunHudEditor.paint(g,font,report,x+(w-rw)/2,mid-hh/2,rw,hh,scale);
                }else if(!gems.isEmpty() && cfg.showCrystalChecklist){
                    CrystalTracker.preview(g,sample,x+w/2,mid,w-28,bottom-top-8);
                }else MenuType.center(g,sample,x+w/2,mid-6,11,0xffb8deda);
                MenuType.draw(g,sampleNote,x+10,y+panel-16,8,DIM);
            }
        }
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public void onClose(){if(choices!=null){choices=null;rebuildWidgets();}else window.onClose();}
}