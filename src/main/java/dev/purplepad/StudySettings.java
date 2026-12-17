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
class StudySettings extends Screen {
    private static final int PAPER=0xff2d2430, LINE=0xff553e50, TYPE=0xfff5e9f1, DIM=0xffc9b5c4, PINK=0xffeda1c1;
    final BrowseDetail window;
    final String section;
    private final Identifier heading;
    final NucleusConfig cfg=NucleusMod.CONFIG;
    private final List<Row> rows=new ArrayList<>();
    int tab, nextY, rowRight;
    String focusLabel;
    private int highlightY=-1;
    private long highlightUntil;
    private int floorIndex=7,pressX,pressY;
    private long pressedAt;
    private String[] choices;
    private Consumer<Integer> choose;
    private String choiceTitle;
    private int listScroll;
    boolean volumeDirty;
    private String sample="",sampleNote="";
    private List<net.minecraft.util.FormattedCharSequence> ragLines=List.of();
    private TimerConfig padPreview;
    private String minutes="10";
    private final long sampleStart=System.nanoTime();
    boolean showingChoices(){return choices!=null;}
    boolean dismissChoices(){
        if(choices==null)return false;
        choices=null;window.sheetScroll(listScroll);rebuildWidgets();return true;
    }
    private List<String> report=List.of();
    private int reportWidth;
    private record Row(String name,String detail,int y,int height){
        Row(String name,String detail,int y){this(name,detail,y,34);}
    }
    private static final List<String> PAGES=List.of("Secrets and rooms","Waypoints","Speedruns","Appearance","Gameplay","Crystal checklist","Tool finder","Timer and stopwatch","HUD & alerts","NPC highlights","Sounds","Themes and effects","Damage numbers","Purple Pad Timer","Item rarity backgrounds","Dungeon records","Dungeon misc","Crimson swipes");
    static StudySettings create(BrowseDetail w,String name){
        if(name.equals("CN Gambling"))return new CnGamblingSettings(w);
        if(!PAGES.contains(name))return null;
        return new StudySettings(w,name);
    }
    StudySettings(BrowseDetail w,String name){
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
    void control(String name,String value,int x,int y,int w,boolean dropdown,Runnable action){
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
    int row(String name,String description,int controls){
        int y=nextY;
        if(name.equals(focusLabel)){
            highlightY=y;highlightUntil=System.nanoTime()+2_000_000_000L;
            window.sheetScroll(Math.max(0,y-65));
        }
        rows.add(new Row(MenuType.fit(name,rowRight-26-controls,10.5f),MenuType.fit(description,rowRight-26-controls,8.1f),y));nextY+=34;return y;
    }
    void toggle(String name,String description,boolean on,Consumer<Boolean> setter){
        int y=row(name,description,29),w=27;
        button(name,rowRight-w,y+5,w,22,()->{setter.accept(!on);cfg.save();rebuildWidgets();},(g,l,t,hot)->{
            if(!cfg.pillMenuSwitches){DiamondControl.marker(g,l+w/2,t+11,7,hot?TYPE:PINK,on?1:0,true);return;}
            KcaMenu.round(g,l+2,t+5,23,12,6,on?PINK:0xff574859);
            KcaMenu.round(g,l+(on?14:4),t+7,8,8,4,on?0xff302030:0xffc8b8c9);
        });
    }
    void action(String name,String desc,String text,Runnable action){
        int y=row(name,desc,96);control(name,text,rowRight-91,y+6,91,false,action);
    }
    void select(String name,String desc,String value,String[] values,Consumer<Integer> setter){
        int y=row(name,desc,103);
        control(name,value,rowRight-100,y+6,100,true,()->{listScroll=window.sheetScroll(0);choices=values;choose=setter;choiceTitle=name;rebuildWidgets();});
    }
    <E extends Enum<E>> void selectEnum(String name,String desc,E value,E[] options,Consumer<E> setter){
        select(name,desc,value.toString(),Arrays.stream(options).map(Object::toString).toArray(String[]::new),i->setter.accept(options[i]));
    }
    void tabs(String... labels){
        if(section.equals("Speedruns")){
            RunHistoryScreen.tabs(this::addRenderableWidget,19,tab,index->{
                if(index>=3){minecraft.gui.setScreen(new RunHistoryScreen(window,index==3));return;}
                window.sheetScroll(0);tab=index;rebuildWidgets();
            });
            nextY=59;return;
        }
        int x=19;
        for(int i=0;i<labels.length;i++){
            int index=i,w=(int)Math.ceil(MenuType.width(labels[i],10))+15;
            button(labels[i],x,38,w,20,()->{
                window.sheetScroll(0);tab=index;rebuildWidgets();
            },(g,l,t,hot)->{
                MenuType.center(g,labels[index],l+w/2,t+4,10,index==tab?TYPE:hot?PINK:DIM);
                if(index==tab)g.fill(l,t+17,l+w,t+19,PINK);
            });
            x+=w+2;
        }
        nextY=59;
    }
    void flushVolume(){if(splitsDirty){NucleusMod.SPEEDRUN.save();splitsDirty=false;}if(volumeDirty){volumeDirty=false;cfg.save();}}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){
        boolean used=super.mouseReleased(e);flushVolume();return used;
    }
    private void choices(){
        int w=Math.min(205,width-16),h=(choices.length+1)*23+10,x=(width-w)/2,y=Math.max(1,(height-h)/2);
        for(int i=0;i<choices.length;i++){
            int idx=i;String label=choices[i];
            button(label,x+5,y+25+i*23,w-10,21,()->{
                var setter=choose;choices=null;window.sheetScroll(listScroll);setter.accept(idx);cfg.save();rebuildWidgets();
            },(g,l,t,hot)->{if(hot)KcaMenu.round(g,l,t,w-10,21,2,0xff55394d);MenuType.draw(g,label,l+7,t+5,10,TYPE);});
        }
        button("Close choices",x+w-23,y+2,21,20,this::dismissChoices,(g,l,t,hot)->MenuType.draw(g,"×",l+7,t+3,12,PINK));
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
    private void hudStyle(String title,HudStyle current,Consumer<HudStyle> set) {
        var styles=HudStyle.values();
        select(title,"Simple text or a styled HUD panel.",current.label,Arrays.stream(styles).map(s->s.label).toArray(String[]::new),i->set.accept(styles[i]));
    }
    private void slider(String name,String desc,int min,int max,int value,String suffix,IntConsumer set) {
        int y=row(name,desc,144);
        addRenderableWidget(new IntSlider(rowRight-136,y+6,136,"",min,max,value,suffix,n->{set.accept(n);volumeDirty=true;}));
    }
    private NucleusUi.NEditBox input(String name,String value,int x,int y,int w,int limit) {
        var field=new NucleusUi.NEditBox(font,x,y+6,w,19,Component.literal(name));
        field.setMaxLength(limit);field.setValue(value);return addRenderableWidget(field);
    }
    private void colorField(String name,String detail,int rgb,IntConsumer set){
        int y=row(name,detail,201);
        var field=input(name,String.format(Locale.ROOT,"#%06X",rgb&0xffffff),rowRight-82,y,82,7);
        field.setResponder(s->{
            int parsed=CombatRules.hex(s);
            field.setTextColor(parsed<0?0xffff7070:TYPE);
            if(parsed>=0){set.accept(parsed);volumeDirty=true;}
        });
        int[] colors={0xff5555,0xffaa00,0xffff55,0x55ff55,0x55ffff,0x5555ff,0xff55ff,0xffffff};
        for(int i=0;i<colors.length;i++){
            int c=colors[i];
            button(name+" "+Integer.toHexString(c),rowRight-198+(i%4)*21,y+2+(i/4)*14,20,14,
                ()->field.setValue(String.format(Locale.ROOT,"#%06X",c)),(g,x,t,hot)->{
                    if(hot)KcaTheme.rounded(g,x,t,20,14,3,TYPE);
                    KcaTheme.rounded(g,x+2,t+2,16,10,2,0xff000000|c);
                });
        }
        button("Select "+name,rowRight-108,y+5,24,22,()->{
            setFocused(field);field.moveCursorToEnd(false);field.setHighlightPos(0);
        },(g,x,t,hot)->{
            int color=CombatRules.hex(field.getValue());
            DiamondControl.marker(g,x+12,t+11,9,color<0?0xffff7070:0xff000000|color,1,color>=0);
        });
    }
    private void countField(String name,String detail,long count,long minimum,LongConsumer set){
        int y=row(name,detail,194);
        var field=input(name,Long.toString(count),rowRight-189,y,109,20);
        control(name,"Save",rowRight-74,y+6,74,false,()->{
            long value=com.nucleus.SpeedrunStore.editedRunCount(field.getValue(),count,minimum);
            if(value<0){field.setTextColor(0xffff7070);return;}
            set.accept(value);NucleusMod.SPEEDRUN.save();rebuildWidgets();
        });
    }
    private void textField(String name,String detail,String value,Consumer<String> update){
        int y=row(name,detail,210);
        input(name,value,rowRight-205,y,205,64).setResponder(s->{update.accept(s);volumeDirty=true;});
    }
    private String lastRagMessage;
    private void updateRagSample(){
        lastRagMessage=cfg.ragMessage;
        var sampleText=Component.literal(KcaChat.PREFIX+CombatRules.ragMessage(cfg.ragMessage,988));
        ragLines=font.split(sampleText,Math.max(40,width-rowRight-65));
    }

    private void split(String id,int index){
        var store=NucleusMod.SPEEDRUN;
        int y=nextY-4;
        String label=com.nucleus.SpeedrunStore.NAMES.getOrDefault(id,id);
        rows.add(new Row(index<0?label+"  ·  Always last":label,"",nextY,25));
        nextY+=25;
        var field=input("Split name",store.displayName(id),rowRight-250,y,155,25);
        field.setResponder(s->{store.editSplitName(id,s);splitsDirty=true;});
        if(index>0)arrow("Move up",rowRight-90,y+6,true,()->{store.moveUp(id);rebuildWidgets();});
        if(index>=0 && index<store.order.size()-1)arrow("Move down",rowRight-62,y+6,false,()->{store.moveDown(id);rebuildWidgets();});
        button("Enable split",rowRight-27,y+5,27,22,()->{store.setEnabled(id,!store.isEnabled(id));rebuildWidgets();},
            (g,l,t,hot)->DiamondControl.marker(g,l+13,t+11,7,hot?TYPE:PINK,store.isEnabled(id)?1:0,true));
    }
    private boolean splitsDirty;
    private void full(String caption){action(caption,"", "Open",()->window.openEditor());}
    void page(){
        nextY=44;rowRight=width-22;
        
        if(section.equals("Secrets and rooms")){
            rowRight=(int)(width*.56);
            toggle("Secrets HUD","Show room and secret counts during a run.",RunStats.hud,v->RunStats.options(v,RunStats.chat));
            hudStyle("Counter style",RunStats.style(),RunStats::setStyle);
            String[] modes={"Off","Local","Party chat"};select("Run report","Where the report appears.",modes[!RunStats.chat?0:RunStats.shareRows?2:1],modes,i->{RunStats.shareRows=i==2;RunStats.options(RunStats.hud,i!=0);});
            action("Secrets message","Customize the report text.","Edit text",()->minecraft.gui.setScreen(new SecretMessageScreen(window)));
            if(RunStats.hud){
                report=RunHudEditor.sample();reportWidth=report.stream().mapToInt(font::width).max().orElse(0)+(RunStats.simple?2:12);
            }
            full("Counter settings");sample=RunStats.hud?"9 secrets   ·   3–5 rooms":"HUD hidden";sampleNote="Sample dungeon run";
        }else if(section.equals("Speedruns")){
            tabs("Timer","Goals & alerts","Splits","Personal best","Run history");
            var store=NucleusMod.SPEEDRUN;
            if(tab==0){
                rowRight=(int)(width*.57);
                toggle("Track Nucleus runs","Time your Nucleus runs.",cfg.speedrunEnabled,v->{cfg.speedrunEnabled=v;if(!v)SpeedrunManager.resetRun(false);});
                toggle("Safe mode","Restrict warps during a run.",cfg.safeMode,v->cfg.safeMode=v);
                toggle("Automatic safe mode","Enable warp protection after several runs in one lobby.",cfg.autoSafeMode,v->cfg.autoSafeMode=v);
                toggle("Lobby PB","Show the lobby best on the timer.",cfg.showLobbyBest,v->cfg.showLobbyBest=v);
                toggle("Lobby summary","Print a summary when you leave after two or more runs.",cfg.lobbySummary,v->cfg.lobbySummary=v);
                slider("Start distance","Extra distance beyond the start area.",0,64,cfg.speedrunStartOffset," blocks",v->cfg.speedrunStartOffset=v);
                if(cfg.autoSafeMode)slider("Runs before safe mode","Completed runs in this lobby.",1,20,cfg.autoSafeModeRuns,"",v->cfg.autoSafeModeRuns=v);
                sample=cfg.speedrunEnabled?"02:37.6   ·   5 / 5 crystals":"HUD hidden";sampleNote="Sample Nucleus run";
            }else if(tab==1){
                toggle("Run counter","Show lobby and lifetime runs.",cfg.showRunCounter,v->cfg.showRunCounter=v);
                toggle("Run goal HUD","Track progress toward a lifetime target.",cfg.showRunGoal,v->cfg.showRunGoal=v);
                countField("Run goal","Set a target of at least one run.",store.runGoal,1,v->store.runGoal=v);
                countField("Run total","Type a number or use + to add runs.",store.displayedRuns(),0,v->store.manualRunTotal=v);
                if(store.manualRunTotal>=0)action("Use tracked total","Return to "+store.completedRuns+" recorded runs.","Restore",()->{store.manualRunTotal=-1;store.save();rebuildWidgets();});
                toggle("Downtime alert","Warn once at 10 seconds over your recent average.",cfg.downtimeAlert,v->cfg.downtimeAlert=v);
                if(cfg.downtimeAlert){
                    textField("Warning headline","Clear for the default headline.",cfg.downtimeHeadline,v->cfg.downtimeHeadline=v.isBlank()?NucleusConfig.DEFAULT_DOWNTIME_HEADLINE:v);
                    textField("Warning subtitle","Clear for the default subtitle.",cfg.downtimeSubtitle,v->cfg.downtimeSubtitle=v.isBlank()?NucleusConfig.DEFAULT_DOWNTIME_SUBTITLE:v);
                }
            }else{
                if(SpeedrunManager.state()==SpeedrunManager.State.RUNNING){
                    control("Pause or resume",SpeedrunManager.manuallyPaused()?"Resume":"Pause",rowRight-218,12,73,false,()->{SpeedrunManager.toggleDowntime();rebuildWidgets();});
                    control("Skip split","Skip",rowRight-138,12,64,false,SpeedrunManager::skipSplit);
                    control("Reset run","Reset",rowRight-68,12,68,false,()->{SpeedrunManager.resetRun();rebuildWidgets();});
                }
                for(int i=0;i<store.order.size();i++)split(store.order.get(i),i);
                split("place",-1);
            }
        }else if(section.equals("Waypoints")){
            rowRight=(int)(width*.56);
            toggle("Automatic placement","Use both Door Guardians.",cfg.templeAutoPlace,v->cfg.templeAutoPlace=v);
            toggle("Waypoint names","Show names over markers.",cfg.waypointText,v->cfg.waypointText=v);
            toggle("Link lines","Connect the three temple markers.",cfg.templeLinkLines,v->cfg.templeLinkLines=v);
            action("NPC highlights","Mark NPCs and manage saved locations.","Open",()->window.mapOpen(0,"NPC highlights"));
            full("Waypoint settings");sample="Jungle Temple   ·   84 m";sampleNote="Sample world marker";
        }else if(section.equals("Appearance")){
            select("Menu typeface","Choose a type style for menu controls.",MenuType.face(),MenuType.FACES,MenuType::chooseFace);
            select("Set all HUD styles","Apply a style to every HUD, including enabled chest panels.","Choose style",
                Arrays.stream(HudStyle.values()).map(s->s.label).toArray(String[]::new),i->{
                    try { HudStyle.values()[i].applyToAll(); }
                    catch (java.io.IOException e) { minecraft.gui.hud.getChat().addClientSystemMessage(Component.literal("Could not save timer style.")); }
                });
            hudStyle("Nucleus and clock HUD style",HudTint.style(),v->cfg.nucleusHudStyle=v);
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
        }else if(section.equals("Dungeon misc")){
            rowRight=(int)(width*.59);
            toggle("Ragnarock countdown","Show the remaining strength buff.",cfg.ragHud,v->cfg.ragHud=v);
            selectEnum("Countdown style","Choose a timer, sword or bar.",cfg.ragStyle,NucleusConfig.RagStyle.values(),v->cfg.ragStyle=v);
            if(cfg.ragStyle==NucleusConfig.RagStyle.SWORD)colorField("Sword color","Tints blade and grip.",cfg.ragBladeColor,v->cfg.ragBladeColor=v);
            else if(cfg.ragStyle!=NucleusConfig.RagStyle.TIMER)colorField("Fill color","Pick a color or enter hex.",cfg.ragSwordColor,v->cfg.ragSwordColor=v);
            else colorField("Timer color","Pick a color or enter hex.",cfg.ragTimerColor,v->cfg.ragTimerColor=v);
            toggle("Strength in chat","Show your bonus privately after a successful cast.",cfg.ragChat,v->cfg.ragChat=v);
            action("Rag message","Choose the text, colors and values.","Edit text",()->minecraft.gui.setScreen(SecretMessageScreen.rag(window)));
            if(cfg.ragChat)updateRagSample();
            action("HUD position","Move or resize the countdown.","Edit HUD",()->MoveHudScreen.open(window));
            sample="Ragnarock";sampleNote="Test in game with /kca ragtest";
        }else if(section.equals("Crimson swipes")){
            toggle("Swipe range guide","Draw a circle at your feet. Base radius is 3 blocks.",cfg.swipeGuide,v->cfg.swipeGuide=v);
            toggle("Include armor reach","Estimate full stacks. Basic adds 0.5 blocks, Hot and higher add 1.",cfg.swipeTierRange,v->cfg.swipeTierRange=v);
            toggle("Only at 10 stacks","Hide the ring until Dominus reaches 10 stacks.",cfg.swipeAtTen,v->cfg.swipeAtTen=v);
            colorField("Circle color","Pick a color or enter hex.",cfg.swipeColor,v->cfg.swipeColor=v);
            toggle("Require Crimson armor","Only show with at least two Crimson pieces equipped.",cfg.swipeArmorOnly,v->cfg.swipeArmorOnly=v);
        }else if(section.equals("Purple Pad Timer")){
            rowRight=(int)(width*.56);
            var timer=PurplePadClient.timerConfig();padPreview=timer;
            toggle("Show boss countdown","Show the countdown during the boss fight.",timer.enabled,v->window.editTimer(t->t.enabled=v));
            toggle("Text shadow","Add a shadow behind the countdown.",timer.shadow,v->window.editTimer(t->t.shadow=v));
            hudStyle("HUD style",timer.style(),v->window.editTimer(t->t.setStyle(v)));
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
            tabs("General","Chest overlay");
            if(tab==1){
                selectEnum("Chest value","Drag to move, drag the corner to resize, scroll for more.",
                    cfg.chestValue,NucleusConfig.ChestStyle.values(),v->cfg.chestValue=v);
                selectEnum("Sort items","Order the list by total value, quantity or name.",
                    cfg.chestOrder,NucleusConfig.ChestOrder.values(),v->cfg.chestOrder=v);
                toggle("Highlight chest slots","Hover a row to locate every matching stack.",cfg.chestHighlight,v->cfg.chestHighlight=v);
                toggle("Subtract open cost","Deduct the dungeon chest price from estimated profit.",cfg.chestDeductCost,v->cfg.chestDeductCost=v);
                toggle("Storage profit","Also show net after fees and costs in storage.",cfg.chestStorageNet,v->cfg.chestStorageNet=v);
                slider("Selling fee","Percent of item value deducted from profit.",0,100,cfg.chestFeePercent,"%",v->cfg.chestFeePercent=v);
                slider("Extra costs","Coins spent per chest. Click the number to type.",0,100000000,cfg.chestExtraCost,"",v->cfg.chestExtraCost=v);
                slider("Chest scale","Resize text, icons and controls together.",60,200,cfg.chestScale,"%",v->cfg.chestScale=v);
                slider("Panel width","Width before scaling.",134,360,cfg.chestWidth,"",v->cfg.chestWidth=v);
                slider("Visible rows","Maximum items before scrolling.",1,54,cfg.chestRows,"",v->cfg.chestRows=v);
                action("Reset chest panel","Restore automatic placement and default size.","Reset",()->{
                    cfg.chestPanelX=cfg.chestPanelY=-1;cfg.chestWidth=174;cfg.chestRows=7;cfg.chestScale=100;cfg.save();rebuildWidgets();
                });
                return;
            }
            toggle("Game HUD","Show KCA overlays in game.",cfg.showGameplayHud,v->cfg.showGameplayHud=v);
            toggle("SkyBlock pack priority","Load the server pack below local packs on the next resource reload.",
                cfg.skyBlockPackBelowLocal,v->cfg.skyBlockPackBelowLocal=v);
            toggle("Quiet chat","Reduce KCA chat output.",cfg.quietChat,v->cfg.quietChat=v);
            toggle("Ubik reminder","Remind you when Split or Steal is ready.",cfg.ubikReminder,v->cfg.ubikReminder=v);
            full("Gameplay settings");
            action("Reset all KCA settings","Restore the defaults across the mod.","Reset…",()->ConfirmResetScreen.open(window));
        }else if(section.equals("Timer and stopwatch")){
            control("Move or resize clocks","Edit HUD",rowRight-88,13,88,false,()->MoveHudScreen.open(window));
            int y=row("Timer (minutes)","",205);
            var input=new NucleusUi.NEditBox(font,rowRight-201,y+6,58,19,Component.literal("Minutes"));
            input.setMaxLength(5);
            input.setValue(minutes);input.setResponder(s->{minutes=s;input.setTextColor(TYPE);});addRenderableWidget(input);
            control("Start timer","Start",rowRight-136,y+6,64,false,()->{
                if(minutes.matches("[0-9]{1,5}") && Integer.parseInt(minutes)>0 && Integer.parseInt(minutes)<=10080)KcaClocks.setTimer(Integer.parseInt(minutes));
                else {setFocused(input);input.setTextColor(0xffff7070);}
            });
            control("Cancel timer","Cancel",rowRight-67,y+6,67,false,()->KcaClocks.setTimer(0));
            y=row("Stopwatch","",145);
            control("Start or pause stopwatch",KcaClocks.running()?"Pause":KcaClocks.paused()?"Resume":"Start",rowRight-136,y+6,64,false,()->{
                KcaClocks.watch(KcaClocks.running()?"pause":KcaClocks.paused()?"resume":"start");rebuildWidgets();
            });
            control("Reset stopwatch","Reset",rowRight-67,y+6,67,false,()->{KcaClocks.watch("reset");rebuildWidgets();});
            toggle("Clock HUD","Show the active timer or stopwatch.",cfg.clockHud,v->cfg.clockHud=v);
            toggle("Ubik HUD","Show the Split or Steal cooldown.",cfg.ubikHud,v->cfg.ubikHud=v);
        }else if(section.equals("Crystal checklist")){
            rowRight=(int)(width*.56);toggle("Show collected crystals","Show the crystals in your HUD.",cfg.showCrystalChecklist,v->cfg.showCrystalChecklist=v);
            var layouts=NucleusConfig.CrystalLayout.values();
            select("HUD layout","Arrange crystal names and icons.",cfg.crystalLayout.label,Arrays.stream(layouts).map(e->e.label).toArray(String[]::new),i->cfg.crystalLayout=layouts[i]);
            toggle("Follow speedrun order","Use the order in Speedruns → Splits.",cfg.followSpeedrunOrder,v->cfg.followSpeedrunOrder=v);
            var order=cfg.checklistOrder();
            int gemHeight=cfg.followSpeedrunOrder?Math.clamp((height-nextY-8)/order.size(),19,34):34;
            for(int i=0;i<order.size();i++){
                var gem=order.get(i);int index=i;
                rows.add(new Row("", "",nextY,gemHeight));
                int y=nextY+(gemHeight-34)/2;
                nextY+=gemHeight;
                gems.add(new GemRow(gem,y));
                if(cfg.followSpeedrunOrder)continue;
                if(i>0)arrow("Move "+gem.label+" up",rowRight-52,y+6,true,()->{cfg.moveCrystal(index,index-1);rebuildWidgets();});
                if(i+1<order.size())arrow("Move "+gem.label+" down",rowRight-25,y+6,false,()->{cfg.moveCrystal(index,index+1);rebuildWidgets();});
            }
            sample=cfg.showCrystalChecklist?CrystalTracker.sampleChecklist():"HUD hidden";sampleNote="Sample Crystal Hollows run";
        }else if(section.equals("HUD & alerts")){
            rowRight=(int)(width*.56);
            tabs("HUD","Alerts","Party messages");
            if(tab==0){
                sample=cfg.balTimerEnabled?"Bal respawn   ·   04:32":cfg.lobbyDayEnabled?"Crystal Hollows   ·   Day 6":cfg.showStash?"Stash   ·   12 items":"HUD sample hidden";
                sampleNote="Sample Crystal Hollows HUD";
                toggle("Crystal Hollows map","Show your position and discovered landmarks.",cfg.hollowsMap,v->cfg.hollowsMap=v);
                action("Map layers","Set your player arrow and landmark icons.","Edit layers",()->minecraft.gui.setScreen(new HollowsMapSettings(window)));
                toggle("Stash HUD","Show the latest server-reported stash counts.",cfg.showStash,v->cfg.showStash=v);
                toggle("Only in Crystal Hollows","Limit the stash overlay to the Hollows.",cfg.stashHollowsOnly,v->cfg.stashHollowsOnly=v);
                var modes=NucleusConfig.StashCounts.values();select("Stash counts","Choose which totals to display.",cfg.stashCounts.label,Arrays.stream(modes).map(e->e.label).toArray(String[]::new),i->cfg.stashCounts=modes[i]);
                toggle("Tool sets","Show collected Divan tools.",cfg.showToolSets,v->cfg.showToolSets=v);
                toggle("Bal timer","Show the Bal respawn timer.",cfg.balTimerEnabled,v->cfg.balTimerEnabled=v);
                toggle("Lobby day","Show the current Hollows lobby day.",cfg.lobbyDayEnabled,v->cfg.lobbyDayEnabled=v);
                toggle("Terror stacks","Show Terror armor stacks.",cfg.terrorStacksEnabled,v->cfg.terrorStacksEnabled=v);
            }else if(tab==1){
                sample=cfg.petAlertEnabled?"Check your active pet":"Pet warning hidden";sampleNote="Sample alert";
                toggle("Wrong pet","Check for Mole at 5/5 crystals or while detecting in the Mines of Divan.",cfg.petAlertEnabled,v->cfg.petAlertEnabled=v);
                toggle("Low tools","Warn before your scavenged tools run out.",cfg.lowToolsAlertEnabled,v->cfg.lowToolsAlertEnabled=v);
                toggle("Check Mole","Include the active pet in the tool reminder.",cfg.moleToolReminder,v->cfg.moleToolReminder=v);
                toggle("Old or revisited lobby","Warn when joining an old or familiar Hollows lobby.",cfg.badLobbyAlertEnabled,v->cfg.badLobbyAlertEnabled=v);
                full("Alert positions and options");
            }else{
                sample=cfg.balPartyAlert?"Party   ·   Arrived at Bal":"Bal message disabled";sampleNote="Sample party message";
                toggle("Bal arrival","Announce your arrival in Khazad-dûm.",cfg.balPartyAlert,v->cfg.balPartyAlert=v);
                toggle("Rare drops","Announce rare drops to the party.",cfg.rarePartyAlert,v->cfg.rarePartyAlert=v);
                action("Party messages","Edit Bal and rare drop announcements.","Edit text",()->minecraft.gui.setScreen(SecretMessageScreen.party(window,false)));
            }
        }else if(section.equals("NPC highlights")){
            toggle("Highlight NPCs","Mark Yolkar, Professor Robot, Keepers and Door Guardians.",cfg.mobHighlightEnabled,v->cfg.mobHighlightEnabled=v);
            action("Recorded locations","Remove all saved NPC markers.","Clear markers",MobMarkers::clear);
        }else if(section.equals("Sounds")){
            tabs("Objectives","Triggers");
            if(tab==0){
                toggle("Objective sounds","Play audio for enabled triggers.",cfg.objectiveSoundOn,v->cfg.objectiveSoundOn=v);
                int y=row("Objective volume","Applies to all objective cues.",144);addRenderableWidget(new IntSlider(rowRight-136,y+6,136,"",0,200,cfg.objectiveSoundVolume,"%",n->{cfg.objectiveSoundVolume=n;volumeDirty=true;}));
                full("Objective sound mixer");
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
        gems.clear();rows.clear();report=List.of();ragLines=List.of();sample="";sampleNote="";
        if(choices!=null){choices();return;}
        highlightY=-1;
        page();
        focusLabel=null;
    }
    int neededHeight(){return choices==null?nextY+8:(choices.length+1)*23+12;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(choices!=null){
            int w=Math.min(205,width-16),h=(choices.length+1)*23+10,x=(width-w)/2,y=Math.max(1,(height-h)/2);
            g.fill(0,0,width,height,0x99150f19);KcaMenu.round(g,x,y,w,h,3,PAPER);MenuType.draw(g,choiceTitle,x+10,y+6,11,PINK);
        }else{
            int left=19;
            if(section.equals("CN Gambling") || section.equals("Dungeon misc") || section.equals("Crimson swipes") || !MenuType.face().equals("Book serif"))MenuType.draw(g,section,left,13,19,TYPE);
            else g.blit(heading,left,13,left+216,39,0,1,0,1);
            for(var r:rows){
                if(r.y==highlightY && System.nanoTime()<highlightUntil){
                    KcaMenu.round(g,left,r.y,rowRight-left,34,3,0x334f3044);
                    g.fill(left-4,r.y+3,left-2,r.y+31,PINK);
                }
                g.fill(left,r.y,rowRight,r.y+1,LINE);
                MenuType.draw(g,r.name,left+1,r.y+(r.detail.isEmpty()?(r.height-10)/2:6),10.5f,TYPE);
                if(!r.detail.isEmpty())MenuType.draw(g,r.detail,left+1,r.y+19,8.1f,DIM);
            }
            if(section.equals("Timer and stopwatch")){
                MenuType.draw(g,KcaClocks.remaining(),151,56,9,PINK);
                MenuType.draw(g,KcaClocks.status().substring("Stopwatch ".length()),151,90,9,PINK);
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
                if(section.equals("Dungeon misc")){
                    int ticks=CombatRules.DURATION-(int)(((System.nanoTime()-sampleStart)/50_000_000L)%CombatRules.DURATION);
                    if(cfg.ragChat && !Objects.equals(lastRagMessage,cfg.ragMessage))updateRagSample();
                    int lines=Math.min(ragLines.size(),Math.max(0,(bottom-top-48)/(font.lineHeight+1)));
                    int space=lines>0?lines*(font.lineHeight+1)+14:0;
                    if(lines>0){
                        int ty=bottom-space+5;
                        KcaMenu.round(g,x+12,ty-3,w-24,space-6,2,0xe0141119);
                        for(int i=0;i<lines;i++)g.text(font,ragLines.get(i),x+15,ty+i*(font.lineHeight+1),0xffffffff,true);
                    }
                    mid=(top+bottom-space)/2;
                    float scale=Math.min(2.5f,Math.min((w-30f)/CombatDisplay.width(font),(bottom-top-space-6f)/CombatDisplay.height()));
                    CombatDisplay.draw(g,font,x+(w-Math.round(CombatDisplay.width(font)*scale))/2,mid-Math.round(CombatDisplay.height()*scale/2),scale,ticks);
                }else if(padPreview!=null && padPreview.enabled){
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
