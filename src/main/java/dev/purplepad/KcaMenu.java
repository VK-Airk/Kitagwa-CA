package dev.purplepad;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;



import com.nucleus.NucleusMod;
import com.nucleus.client.KcaNucleusSettings;
import com.nucleus.client.MoveHudScreen;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class KcaMenu extends Screen {
    enum Page { ROOT, DUNGEONS, GLOBAL }
    private static final int[] COLORS={0xFFB7AACD,0xFFDCB7B0,0xFF86D8EC,0xFFFFC877,0xFF94E1BD,0xFFF499B8,0xFFF2EBDB};
    private static final String[] NAMES={"Lavender","Dusty peach","Aqua","Amber","Mint","Rose","Ivory"};
    private static final String TEXT_CODES="bd6ae5cf";
    private static final String[] TEXT_NAMES={"Aqua","Pink","Gold","Green","Yellow","Purple","Red","White"};
    private final Page page;
    private final Screen parent;
    private boolean secrets, records, appearance, rarity;
    private int recordFloor=7;
    private RarityEditor rarityEditor;
    private EditBox search;
    String query="";
    private boolean focusSearch;
    private int resultPage, lastResultPage;
    private Runnable firstResult;
    SettingsSearch.Hit searchHit;
    private record Match(Target target,String name,String text,String section){}
    private final List<Match> searchable=new ArrayList<>();
    private record Target(String name,String keywords,Runnable open,net.minecraft.world.item.Item icon){
        Target(String name,String keywords,Runnable open){this(name,keywords,open,null);}
    }
    private final List<Target> targets=new ArrayList<>();
    private final List<Button> branchWidgets=new ArrayList<>(), results=new ArrayList<>();
    private static final Identifier LOGO=Identifier.fromNamespaceAndPath("kca","textures/logo.png");
    private FanArt artwork;
    private boolean artworkPinned;
    private FanArt artwork(){
        boolean pinned=com.nucleus.NucleusMod.CONFIG.marinHome;
        if(pinned!=artworkPinned){artwork=null;artworkPinned=pinned;}
        if(com.nucleus.NucleusMod.CONFIG.marinHome && artwork==null){
            var portrait=FanArt.branch(true);
            if(portrait.visible())artwork=portrait;
        }
        if(artwork==null)artwork=parent instanceof KcaMenu menu ? menu.artwork() : FanArt.next();
        return artwork;
    }
    static final int BAR=25, FOOT=18;
    private static final int TEXT=0xfff2e7ef;
    // Coordinates for the branch diagram are local to the window body.
    int windowX=-1,windowY=-1,windowW,windowH;
    private int gesture,grabX,grabY;
    int selectedBranch;
    private static final String[] BRANCH_NAMES={"Nucleus","General","Dungeons","Chat commands","Crimson"};
    public static void round(GuiGraphicsExtractor g,int x,int y,int w,int h,int radius,int color){
        KcaTheme.rounded(g,x,y,w,h,radius,color);
    }
    public static com.nucleus.client.NucleusUi.NButton sectionTab(String text,int x,int y,int w,int h,int accent,boolean selected,Runnable change){
        return new com.nucleus.client.NucleusUi.NButton(x,y,w,h,Component.literal(text),b->change.run()){
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float tick){
                int center=getX()+w/2;
                MenuType.center(g,text,center,getY()+3,10,selected?0xfff7e8f2:isHoveredOrFocused()?accent|0xff000000:0xffcbbaca);
                if(selected){
                    int half=Math.min(w/2,Math.round(MenuType.width(text,10)/2)+5);
                    g.fill(center-half,getY()+h-3,center+half,getY()+h-2,accent|0xff000000);
                    DiamondControl.marker(g,center,getY()+h-2,2,accent|0xff000000,1,true);
                }
            }
        }.accent(accent).selected(selected);
    }
    public static Button windowTab(String text,int x,int y,int w,int h,int accent,boolean selected,Runnable action){
        return new Button(x,y,w,h,Component.literal(text),b->action.run(),label->label.get()){
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float tick){
                int left=getX(),top=getY();
                if(selected || isHoveredOrFocused())round(g,left,top,w,h,2,
                    KcaTheme.tint(0xff24232b,accent,selected?27:13));
                if(text.equals("Home")){
                    g.blit(HOME_ICON,left+(w-10)/2,top+(h-10)/2,left+(w+10)/2,top+(h+10)/2,0,1,0,1);return;
                }
                MenuType.center(g,getMessage().getString(),left+w/2,top+(h-8)/2,text.equals("Credits")?7.2f:8.5f,selected?0xfffaf5fa:isHoveredOrFocused()?accent:0xffc8c4cb);
            }
        };
    }
    private Button pill(String text,int x,int y,int w,int h,int accent,boolean selected,Runnable action){
        return addRenderableWidget(windowTab(text,x,y,w,h,accent,selected,action));
    }
    private boolean embedded(){return !home();}
    private boolean detail(){return this instanceof BrowseDetail;}
    void inheritArtwork(KcaMenu previous){
        artwork=previous.artwork;
        artworkPinned=previous.artworkPinned;
    }
    KcaMenu categoryHome(int branch){
        var root=new KcaMenu(Page.ROOT);
        root.selectedBranch=branch;root.cluster=true;root.inheritArtwork(this);return root;
    }
    String locationTitle(){
        if(page==Page.GLOBAL)return rarity?"Item rarity backgrounds":appearance?"Appearance":"Gameplay";
        return records?"Dungeon records":secrets?"Secrets and rooms":"Purple Pad Timer";
    }
    boolean pageForPreview(){return page==Page.DUNGEONS && secrets && !records;}
    int branchIndex(){return home()?selectedBranch:page==Page.DUNGEONS?2:1;}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(!query.isBlank() && dy!=0 && mx>=windowX && mx<windowX+windowW && my>=bodyY() && my<bodyY()+windowH){
            int next=Math.clamp(resultPage+(dy<0?1:-1),0,lastResultPage);
            if(next!=resultPage){resultPage=next;searchResults();}
            return true;
        }
        if(detail() && query.isBlank() && mx>=windowX && mx<windowX+windowW && my>=bodyY()+windowH-33 && my<bodyY()+windowH && dy!=0){
            scrollRail(dy<0?1:-1);return true;
        }
        return super.mouseScrolled(mx,my,dx,dy);
    }
    private static final int TITLE=18;
    static final int CLASSIC_WIDTH=396, CLASSIC_HEIGHT=215;
    static final int CLASSIC_BODY=0xff201c24, CLASSIC_BAR=0xff392c39;
    private void fitWindow(){
        if(frameW>0 && gesture==0){
            windowX=frameX;windowY=frameY;windowW=frameW;windowH=frameH;
        }
        int maxW=Math.max(1,width-4),maxH=Math.max(1,height-TITLE-4);
        windowW=Math.clamp(windowW==0?Math.min(CLASSIC_WIDTH,width*9/10):windowW,Math.min(334,maxW),maxW);
        windowH=Math.clamp(windowH==0?CLASSIC_HEIGHT:windowH,Math.min(215,maxH),maxH);
        windowX=Math.clamp(windowX<0?(width-windowW)/2:windowX,0,width-windowW);
        windowY=Math.clamp(windowY<0?(height-windowH-TITLE)/2:windowY,0,Math.max(0,height-windowH-TITLE));
    }
    static int frameX=-1,frameY=-1,frameW,frameH;
    static void headerLogo(GuiGraphicsExtractor g,net.minecraft.client.gui.Font font,int right,int y,boolean custom){
        if(custom)g.blit(LOGO,right-43,y+4,right-6,y+14,0,1,0,1);
        else MenuType.center(g,"KCA",right-21,y+3,11,KcaTheme.ROSE);
    }
    static boolean hasLogo(){return net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(LOGO).isPresent();}
    boolean home(){return page==Page.ROOT;}
    int bodyY(){return windowY+TITLE;}
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){
        if(page==Page.ROOT && e.button()==MOUSE_BUTTON_LEFT && e.x()>=windowX && e.x()<windowX+windowW){
            if(e.y()>=windowY && e.y()<bodyY()){
                if(super.mouseClicked(e,twice))return true;
                gesture=1;grabX=(int)e.x()-windowX;grabY=(int)e.y()-windowY;return true;
            }
            if(e.x()>=windowX+windowW-14 && e.y()>=bodyY()+windowH-14 && e.y()<bodyY()+windowH){
                gesture=2;grabX=windowX+windowW-(int)e.x();grabY=bodyY()+windowH-(int)e.y();return true;
            }
        }
        if(page==Page.ROOT && !detail() && query.isBlank() && e.button()==MOUSE_BUTTON_LEFT && e.x()>=windowX && e.x()<windowX+windowW && e.y()>=bodyY() && e.y()<bodyY()+windowH){
            setFocused(null);return canvas.down((float)e.x()-windowX,(float)e.y()-bodyY());
        }
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){
        if(canvas.drag((float)e.x()-windowX,(float)e.y()-bodyY()))return true;
        if(gesture==0)return super.mouseDragged(e,dx,dy);
        int oldX=windowX,oldY=windowY;
        if(gesture==1){
            windowX=Math.clamp((int)e.x()-grabX,0,width-windowW);
            windowY=Math.clamp((int)e.y()-grabY,0,height-windowH-TITLE);
        }else{
            windowW=Math.clamp((int)e.x()-windowX+grabX,Math.min(334,width-windowX),width-windowX);
            windowH=Math.clamp((int)e.y()-bodyY()+grabY,Math.min(215,height-bodyY()),height-bodyY());
        }
        frameX=windowX;frameY=windowY;frameW=windowW;frameH=windowH;
        if(gesture==1){
            for(var child:children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)
                widget.setPosition(widget.getX()+windowX-oldX,widget.getY()+windowY-oldY);
        }else rebuildWidgets();
        return true;
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){
        if(gesture!=0){gesture=0;return true;}
        if(canvas.up((float)e.x()-windowX,(float)e.y()-bodyY()))return true;
        return super.mouseReleased(e);
    }
    private String category(){return BRANCH_NAMES[selectedBranch];}
    private int nodeColor(int i){
        return switch(i){case 0->NucleusMod.CONFIG.nucleusAccent;case 1->KcaTheme.ROSE;case 2->NucleusMod.CONFIG.dungeonAccent;case 3->PartyScreen.MINT;default->KuudraScreen.ACCENT;};
    }
    KcaMenu(Page page){this(page,null);}
    KcaMenu(Page page,Screen parent){super(Component.literal("Kitagawa Codex Addons"));this.page=page;this.parent=parent;}
    private static Screen nucleus(KcaNucleusSettings.Section section,Screen parent){return new KcaNucleusSettings(section,parent);}
    public static void openNucleus(){
        var mc=Minecraft.getInstance();
        mc.schedule(()->mc.gui.setScreen(nucleus(KcaNucleusSettings.allSections().getFirst(),new KcaMenu(Page.ROOT))));
    }
    private static Screen kuudraScreen(Screen parent){
        if(KcaEdition.KUUDRA)return new KuudraScreen(parent);
        return parent;
    }
    static Screen chatScreen(Screen parent,boolean shortcuts){
        if(KcaEdition.CHAT)return shortcuts?PartyScreen.shortcutsPage(parent):new PartyScreen(parent);
        return parent;
    }
    static int openCrimson(){
        var mc=Minecraft.getInstance();
        mc.schedule(()->mc.gui.setScreen(new SettingsPage(new KcaMenu(Page.ROOT),4,"Crimson swipes")));
        return 1;
    }
    static int openKuudra(){
        if(!KcaEdition.KUUDRA)return 0;
        var mc=Minecraft.getInstance();mc.schedule(()->mc.gui.setScreen(kuudraScreen(new KcaMenu(Page.ROOT))));return 1;
    }
    static int openWaypointSettings(){
        var mc=Minecraft.getInstance();
        mc.schedule(()->mc.gui.setScreen(new KcaNucleusSettings(
            KcaNucleusSettings.sections(KcaNucleusSettings.Tab.WAYPOINTS).getFirst(),
            new KcaMenu(Page.ROOT)).focusSetting("Waypoint mode")));
        return 1;
    }
    static int open(Page page,String query){
        var mc=Minecraft.getInstance();mc.schedule(()->{
            var screen=new KcaMenu(page,page==Page.ROOT?null:new KcaMenu(Page.ROOT));
            if(query!=null){screen.query=query.trim();screen.focusSearch=true;}
            mc.gui.setScreen(screen);
        });return 1;
    }
    private void show(Screen screen){minecraft.gui.setScreen(screen);}
    public static void generalTabs(java.util.function.Consumer<com.nucleus.client.NucleusUi.NButton> add,int cx,int available,int selected,java.util.function.IntConsumer change){
        int w=(Math.min(368,available)-12)/4,left=cx-(4*w+12)/2;
        String[] labels={"Gameplay","Appearance","Achievements","Item rarity"};
        for(int i=0;i<labels.length;i++){int page=i;add.accept(KcaTheme.tab(labels[i],left+i*(w+4),49,w,selected==i,KcaTheme.ROSE,()->change.accept(page)));}
    }
    public static void generalTabFrom(Screen parent,int tab){
        var screen=parent instanceof KcaMenu menu && menu.page==Page.GLOBAL?menu:new KcaMenu(Page.GLOBAL,parent);
        screen.appearance=tab==1;screen.rarity=tab==3;Minecraft.getInstance().gui.setScreen(screen);
    }
    private void general(boolean style){var screen=new KcaMenu(Page.GLOBAL,this);screen.appearance=style;show(screen);}
    private void dungeon(boolean counter){var screen=new KcaMenu(Page.DUNGEONS,this);screen.secrets=counter;show(screen);}
    private int accent(){return page==Page.DUNGEONS?NucleusMod.CONFIG.dungeonAccent:KcaTheme.ROSE;}
    Button button(String text,int x,int y,int w,int color,Runnable action){
        if(home())return pill(text,x,y,w,19,color,false,action);
        int ink=page==Page.DUNGEONS?KcaTheme.DUNGEON_INK:page==Page.GLOBAL?0xFF100D12:KcaTheme.INK;
        return addRenderableWidget(new TimerSettingsScreen.PixelButton(x,y,w,19,text,color,ink,b->action.run()));
    }
    @Override protected void init(){
        branchWidgets.clear();results.clear();targets.clear();searchable.clear();
        if(page==Page.ROOT)fitWindow();
        int cx=page==Page.ROOT?windowW/2:width/2;
        if(page==Page.ROOT){
            int width=windowW,height=windowH;
            if(KcaEdition.NUCLEUS)for(var s:KcaNucleusSettings.allSections()){
                targets.add(new Target("Nucleus / "+s.displayTitle(),s.title()+" "+s.tab().title+" "+s.desc()+" "+keywords(s.title()),()->show(nucleus(s,this))));
            }
            if(KcaEdition.DUNGEONS)targets.add(new Target("Dungeons / Purple Pad Timer","storm py simple move resize shadow timer color",()->dungeon(false)));
            if(KcaEdition.DUNGEONS)targets.add(new Target("Dungeons / Secrets and rooms","counter report hud chat print scale move colors teammates",()->dungeon(true)));
            if(KcaEdition.GENERAL)targets.add(new Target("General / Timer and stopwatch","timer stopwatch countdown clocks HUD Ubik cube cooldown pause resume",()->show(new SettingsPage(this,1,"Timer and stopwatch"))));
            if(KcaEdition.GENERAL)targets.add(new Target("General / Gameplay","settings master enable quiet chat test commands colors themes accent gameplay hud menu effects animation backgrounds chest value overlay storage profit classic skyblock resource pack priority",()->show(new KcaMenu(Page.GLOBAL,this))));
            if(KcaEdition.GENERAL)targets.add(new Target("General / Damage numbers","damage splash compact precision significant figures critical color symbols",()->show(new DamageSettingsScreen(this))));
            if(KcaEdition.GENERAL)targets.add(new Target("General / Item rarity backgrounds","skyblocker item rarity backgrounds opacity shape palette inventory hotbar custom item color",()->generalTabFrom(this,3)));
            if(KcaEdition.GENERAL)targets.add(new Target("General / Achievements","achievements progress dungeon rooms secrets storm nucleus records milestones",()->show(nucleus(KcaNucleusSettings.achievements(),new KcaMenu(Page.GLOBAL,this)))));
            if(KcaEdition.HAS_HUD)targets.add(new Target("GUI settings","simple kca purple pad fancy gui appearance hud style nucleus counter timer",()->show(new GuiSettingsScreen(this,KcaEdition.DUNGEONS?GuiSettingsScreen.Element.TIMER:GuiSettingsScreen.Element.NUCLEUS))));
            if(KcaEdition.NUCLEUS)for(var section:KcaNucleusSettings.allSections()){
                for(String label:SettingLabels.NUCLEUS.getOrDefault(section.title(),List.of()))
                    targets.add(new Target(label,"Nucleus "+section.title(),()->show(new KcaNucleusSettings(section,this).focusSetting(label))));
            }
            if(KcaEdition.GENERAL)for(String label:List.of("KCA master switch","Quiet chat","Test commands","Game HUD"))
                targets.add(new Target(label,"General settings",()->general(false)));
            if(KcaEdition.GENERAL)for(String label:List.of("Menu background","Menu font","Menu effects","Dungeons accent","Nucleus accent","Beta badges"))
                targets.add(new Target(label,"General appearance "+(label.equals("Menu font")?"Helvetica Arial typography typeface":label.equals("Menu background")?"backdrop theme flat":label.equals("Menu effects")?"Menu FX particles":""),()->general(true)));
            if(KcaEdition.DUNGEONS)for(String label:List.of("Secrets color","Rooms color","Run report","Move / resize counter","Lowest non-Mage rooms and secrets","Hide Blade split recap"))
                targets.add(new Target(label,"Dungeons secrets and rooms "+(label.equals("Run report")?"chat print":""),()->dungeon(true)));
            if(KcaEdition.DUNGEONS)for(String label:List.of("Timer color","Text shadow","Move / resize timer"))
                targets.add(new Target(label,"Dungeons Purple Pad Timer",()->dungeon(false)));
            if(KcaEdition.DUNGEONS)targets.add(new Target("Secrets message","dungeons chat report format template counter",()->show(new SecretMessageScreen(this))));
            if(KcaEdition.DUNGEONS)targets.add(new Target("Dungeon records","floor PBs personal bests records fastest splits",()->{var next=new KcaMenu(Page.DUNGEONS,this);next.records=true;show(next);}));
            if(KcaEdition.GENERAL)targets.add(new Target("General / Appearance","menu theme background font colors",()->general(true)));
            if(KcaEdition.CHAT)targets.add(new Target("Command shortcuts","command arguments key bindings aliases",()->show(chatScreen(this,true))));
            if(KcaEdition.CHAT)targets.add(new Target("Party commands","chat commands party chat prefixes routing help coords chims allinvite shortcuts aliases tester testing",()->show(chatScreen(this,false))));
            if(KcaEdition.NUCLEUS)targets.add(new Target("Nucleus spreadsheet","google sheet",()->KcaNucleusSettings.openSheet(this)));
            if(KcaEdition.DUNGEONS)targets.add(new Target("Dungeons / Dungeon misc","Ragnarock Ragnarok axe strength buff sword",()->show(new SettingsPage(this,2,"Dungeon misc"))));
            if(KcaEdition.KUUDRA)targets.add(new Target("Crimson swipes","Kuudra armor swipe radius range circle",()->show(new SettingsPage(this,4,"Crimson swipes"))));
            if(KcaEdition.KUUDRA)targets.add(new Target("Crimson artwork","kuudra kitagawa marin artist credits",()->show(kuudraScreen(this))));
            if(KcaEdition.NUCLEUS)for(boolean best:List.of(true,false))targets.add(new Target(best?"Personal best":"Run history","Nucleus speedruns PB fastest time records splits",()->{
                var timer=nucleus(KcaNucleusSettings.sections(KcaNucleusSettings.Tab.SPEEDRUNS).getFirst(),this);
                show(new com.nucleus.client.RunHistoryScreen(timer,best));
            }));
            targets.add(new Target("Credits","marin kitagawa fan art",this::openCredits));
            if(KcaEdition.GENERAL && KcaEdition.HAS_HUD)targets.add(new Target("HUD layout editor","move all HUD global move gui position resize overlays",()->MoveHudScreen.open(this)));
            pill("Home",windowX+windowW-Math.min(154,windowW/3)-52,windowY+1,18,16,KcaTheme.PETAL,false,()->{if(detail()){var root=new KcaMenu(Page.ROOT);root.inheritArtwork(this);show(root);}else {cluster=false;canvas.home();query="";rebuildWidgets();}});
            pill("Credits",windowX+32,windowY+2,30,15,KcaTheme.PETAL,false,this::openCredits);
            pill("×",windowX+windowW-19,windowY,17,17,KcaTheme.ROSE,false,()->minecraft.gui.setScreen(null));
            int sw=Math.min(154,windowW/3);
            search=addRenderableWidget(new EditBox(font,windowX+windowW-sw-27,windowY+4,sw,12,Component.literal("Search KCA")){
                @Override public void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
                    if(isFocused()){super.extractWidgetRenderState(g,mx,my,dt);return;}
                    String value=getValue();MenuType.draw(g,value.isEmpty()?"Search KCA…":MenuType.fit(value,getWidth(),9),getX(),getY(),9,value.isEmpty()?KcaTheme.MUTED:TEXT);
                }
            });
            search.setBordered(false);search.setHint(KcaTheme.label("Search KCA…"));search.setMaxLength(64);search.setValue(query);
            if(detail())detailRail();else canvas.layout(windowW,windowH);
            for(var widget:branchWidgets)widget.setPosition(windowX+widget.getX(),bodyY()+widget.getY());
            search.setResponder(v->{query=v;resultPage=0;searchResults();});
            searchResults();if(focusSearch){setFocused(search);focusSearch=false;}return;
        }
        int left=Math.max(4,(width-368)/2),full=width-left*2,nav=Math.min(110,full/3);
        int x=left+nav+10,w=full-nav-16,y=52;
        if(page==Page.DUNGEONS){
            int tabW=(full-16)/3;
            addRenderableWidget(KcaTheme.tab("Purple Pad Timer",left+4,49,tabW,!secrets && !records,accent(),()->{records=false;secrets=false;rebuildWidgets();}));
            addRenderableWidget(KcaTheme.tab("Secrets and rooms",left+8+tabW,49,tabW,secrets && !records,accent(),()->{records=false;secrets=true;rebuildWidgets();}));
            x=left+8;w=full-16;y=72;
            addRenderableWidget(KcaTheme.tab("Records",left+12+tabW*2,49,tabW,records,accent(),()->{records=true;rebuildWidgets();}));
            if(records){
                button("Scan account PBs",x,y,w,accent(),()->{
                    minecraft.gui.setScreen(null);
                    com.nucleus.client.DungeonRecords.scan(minecraft.gui.hud.getChat()::addClientSystemMessage);
                });
                String floor=recordFloor==0?"E":recordFloor<=7?"F"+recordFloor:"M"+(recordFloor-7);
                button("Dungeon floor - "+floor,x,y+22,w,accent(),()->{recordFloor=(recordFloor+1)%15;rebuildWidgets();});
                button("Show fastest splits",x,y+44,w,accent(),()->{
                    minecraft.gui.setScreen(null);
                    com.nucleus.client.DungeonRecords.best(floor,minecraft.gui.hud.getChat()::addClientSystemMessage);
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Fastest segments from runs KCA observed on this floor. Shows FishMod history if KCA has no records yet.")));
            }else if(secrets){
                button(state("Secrets HUD",RunStats.hud),x,y,w,accent(),()->{RunStats.options(!RunStats.hud,RunStats.chat);rebuildWidgets();});
                int half=(w-4)/2;
                button("Run report - "+(!RunStats.chat?"OFF":RunStats.shareRows?"PARTY":"LOCAL"),x,y+22,half,KcaTheme.DUNGEON_BLUE,()->{
                    if(!RunStats.chat){RunStats.chat=true;RunStats.shareRows=false;}
                    else if(!RunStats.shareRows)RunStats.shareRows=true;
                    else {RunStats.chat=false;RunStats.shareRows=false;}
                    RunStats.saveOptions();rebuildWidgets();
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Print one row per player. LOCAL shows you the report. PARTY sends each row to party chat.")));
                button("Lowest contributor - "+RunStats.lowest.name(),x+half+4,y+22,half,accent(),()->{
                    RunStats.lowest=switch(RunStats.lowest){case OFF->RunStats.Lowest.LOCAL;case LOCAL->RunStats.Lowest.PARTY;case PARTY->RunStats.Lowest.OFF;};
                    RunStats.saveOptions();rebuildWidgets();
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Print the fewest rooms and secrets separately. Mages are excluded. LOCAL shows you the result. PARTY shares it with your party.")));
                button("Move / resize",x,y+44,w,accent(),()->show(new RunHudEditor(this)));
                textColor(x,y+66,half,0);textColor(x+half+4,y+66,half,1);
                textColor(x,y+88,w,2);
                button("Secrets message",x,y+110,half,accent(),()->show(new SecretMessageScreen(this)));
                button(state("Hide Blade split recap",RunStats.muteBladeRecap),x+half+4,y+110,half,accent(),()->{RunStats.muteBladeRecap=!RunStats.muteBladeRecap;RunStats.saveOptions();rebuildWidgets();}).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Hide Blade Addons’ final Splits chat summary. Its timer still runs.")));
            }else{
                var c=PurplePadClient.timerConfig();
                button(state("Timer",c.enabled),x,y,w,accent(),()->editTimer(t->t.enabled=!t.enabled));
                button(state("Text shadow",c.shadow),x,y+22,w,KcaTheme.DUNGEON_BLUE,()->editTimer(t->t.shadow=!t.shadow));
                button("Move / resize timer",x,y+44,w,accent(),()->PurplePadClient.openTimer(this));
                palette("Timer color",NucleusMod.CONFIG.timerColor,x,y+66,w,v->NucleusMod.CONFIG.timerColor=v);
            }
        }else{
            var cfg=NucleusMod.CONFIG;
            generalTabs(this::addRenderableWidget,cx,full,rarity?3:appearance?1:0,i->{
                if(i==2) show(nucleus(KcaNucleusSettings.achievements(),this));
                else {appearance=i==1;rarity=i==3;rebuildWidgets();}
            });
            x=left+8;y=72;w=full-16;
            if(rarity){
                if(rarityEditor==null)rarityEditor=new RarityEditor(this);
                rarityEditor.controls(x,y,w);
            }
            else if(appearance){
                int half=(w-4)/2;
                button(state("Menu background",cfg.menuBackground),x,y,half,KcaTheme.ROSE,()->{
                    cfg.menuBackground=!cfg.menuBackground;save();
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Show the KCA theme behind the menus. Switch off for a solid dark background.")));
                button("Menu effects - "+(!cfg.menuEffects?"Off":cfg.subtleMenuEffects?"Subtle":"Full"),x+half+4,y,half,KcaTheme.ROSE,this::cycleMenuEffects);
                button("Menu font - "+MenuType.face(),x,y+22,w,KcaTheme.PETAL,()->{
                    MenuType.chooseFace((java.util.Arrays.asList(MenuType.FACES).indexOf(MenuType.face())+1)%MenuType.FACES.length);save();
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Choose KCA Sans or a Helvetica-style system font. Uses Helvetica when installed, then a compatible sans serif.")));
                if(KcaEdition.DUNGEONS)palette("Dungeons accent",cfg.dungeonAccent,x,y+44,half,v->cfg.dungeonAccent=v);
                if(KcaEdition.NUCLEUS)palette("Nucleus accent",cfg.nucleusAccent,x+half+4,y+44,half,v->cfg.nucleusAccent=v);
                palette("Selection color",cfg.navigationAccent,x,y+88,half,v->cfg.navigationAccent=v);
                button(state("Diamond switches",!cfg.pillMenuSwitches),x+half+4,y+88,half,KcaTheme.PETAL,()->{cfg.pillMenuSwitches=!cfg.pillMenuSwitches;save();});
                button("Credits",x,y+66,(w-4)/2,KcaTheme.PETAL,this::openCredits);
                button(state("Beta badges",cfg.showBetaBadges),x+(w-4)/2+4,y+66,(w-4)/2,KcaTheme.ROSE,()->{
                    cfg.showBetaBadges=!cfg.showBetaBadges;save();
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Show a pink BETA badge above listed testers' names.")));
            }else{
                button(state("KCA",cfg.kcaEnabled),x,y,w,accent(),()->{cfg.kcaEnabled=!cfg.kcaEnabled;if(!cfg.kcaEnabled)PurplePadClient.disableRuntime();save();});
                button(state("Quiet chat",cfg.quietChat),x,y+22,(w-4)/2,KcaTheme.PETAL,()->{cfg.quietChat=!cfg.quietChat;save();});
                button("Damage numbers",x+(w-4)/2+4,y+22,(w-4)/2,KcaTheme.PETAL,()->show(new DamageSettingsScreen(this)));
                button(state("Ubik reminder",cfg.ubikReminder),x+(w+4)/2,y+44,(w-4)/2,KcaTheme.ROSE,()->{cfg.ubikReminder=!cfg.ubikReminder;save();}).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Remind me two hours after opening Split or Steal. Use /kca timer or /kca stopwatch for a separate clock.")));
                button(state("Test commands",cfg.testCommands),x,y+44,(w-4)/2,KcaTheme.PETAL,()->{cfg.testCommands=!cfg.testCommands;save();});
                int half=(w-4)/2;
                button(state("Game HUD",cfg.showGameplayHud),x,y+66,half,KcaTheme.MAUVE,()->{cfg.showGameplayHud=!cfg.showGameplayHud;save();});
                if(KcaEdition.HAS_HUD)button("HUD layout editor",x+half+4,y+66,half,KcaTheme.PETAL,()->MoveHudScreen.open(this));
                button(state("SkyBlock pack below",cfg.skyBlockPackBelowLocal),x,y+88,half,KcaTheme.PETAL,()->{
                    cfg.skyBlockPackBelowLocal=!cfg.skyBlockPackBelowLocal;save();
                }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Put SkyBlock below local packs on the next resource reload.")));
                button("Chest value - "+cfg.chestValue,x+half+4,y+88,half,KcaTheme.ROSE,()->{
                    var styles=com.nucleus.NucleusConfig.ChestStyle.values();
                    cfg.chestValue=styles[(cfg.chestValue.ordinal()+1)%styles.length];save();
                });
            }
        }
        if(page==Page.GLOBAL && !rarity && !appearance && !NucleusMod.CONFIG.sidebarHome)button("Timer and stopwatch",x,y+110,w,KcaTheme.PETAL,()->show(new SettingsPage(this,1,"Timer and stopwatch")));
        if(KcaEdition.HAS_HUD)button("GUI settings",cx-102,footerY(),100,KcaTheme.PETAL,()->show(new GuiSettingsScreen(this,secrets?GuiSettingsScreen.Element.COUNTER:(KcaEdition.DUNGEONS?GuiSettingsScreen.Element.TIMER:GuiSettingsScreen.Element.NUCLEUS))));
        button("Back",cx+2,footerY(),100,KcaTheme.MUTED,this::onClose);
    }
    <T extends net.minecraft.client.gui.components.AbstractWidget> T editorWidget(T widget){
        return addRenderableWidget(widget);
    }
    void refreshEditor(){rebuildWidgets();}
    @Override public void removed(){
        if(rarityEditor!=null)rarityEditor.flush();
        super.removed();
    }
    private int footerY(){
        if(page==Page.GLOBAL && rarity)return Math.min(height-21,232);
        return Math.min(height-22,72+(page==Page.DUNGEONS&&secrets?6:page==Page.GLOBAL ? (appearance || NucleusMod.CONFIG.sidebarHome ? 5 : 6) : 4)*22+12);
    }
    private static String keywords(String title){
        return switch(title){
            case "Jungle Temple" -> "offset coordinates guardian automatic manual set now hotkey waypoint through walls lines";
            case "Custom waypoints" -> "import export clipboard capture keybind remove";
            case "Tool Finder" -> "mines of divan metal detector treasure locator scavenged tools sets hourly";
            case "HUD & alerts" -> "crystal hollows map poi regions landmarks minimap wrong pet mole low tools bad lobby notification terror stacks lobby day bal pet spawn detector";
            case "NPC highlights" -> "yolkar npc box outlines mob markers";
            case "Customization" -> "seasonal particles animation wheel theme sound pack";
            case "CN Gambling" -> "reward animations misc gamble gambling jackpot vault spin rare drop wheel odds preview loot zoom finale settings";
            case "Timing" -> "gambling quick roll quick spin hotkey speed opening game reveal";
            case "Sounds" -> "yolkar crystal apparatus tool key bal place chest";
            case "Achievements" -> "progress unlock challenges";
            case "Waypoints" -> "jungle temple custom";
            case "Speedruns" -> "warp nucleus lobby auto safe runs splits history crystal timer record personal best";
            default -> "";
        };
    }
    private List<Target> pages(int branch){
        var pages=new ArrayList<Target>();
        switch(branch){
            case 0 -> {
                var gambling=KcaNucleusSettings.sections(KcaNucleusSettings.Tab.MISC).getFirst();
                for(var section:KcaNucleusSettings.allSections()){
                    if(section.tab()==KcaNucleusSettings.Tab.MISC || section.tab()==KcaNucleusSettings.Tab.WAYPOINTS && section.index()!=2)continue;
                    pages.add(new Target(section.displayTitle(),section.desc(),()->show(nucleus(section,this)),section.icon()));
                }
                pages.add(new Target(gambling.displayTitle(),gambling.desc(),()->show(nucleus(gambling,this)),gambling.icon()));
                var order=List.of("Tool finder","Waypoints","NPC highlights","Speedruns","Crystal checklist","HUD & alerts","CN Gambling","Sounds","Themes and effects");
                pages.sort(Comparator.comparingInt(target->{int pos=order.indexOf(target.name);return pos<0?order.size():pos;}));
            }
            case 1 -> {
                pages.add(new Target("Gameplay","Master switch, chat output and gameplay HUD",()->general(false)));
                pages.add(new Target("Appearance","Menu background, font, colors and effects",()->general(true)));
                pages.add(new Target("Timer and stopwatch","Countdown, stopwatch and Ubik cooldown HUD",()->show(new SettingsPage(this,1,"Timer and stopwatch"))));
                pages.add(new Target("Damage numbers","Precision, symbols and splash effects",()->show(new DamageSettingsScreen(this))));
                pages.add(new Target("Item rarity backgrounds","Slot colors, opacity and item overrides",()->generalTabFrom(this,3)));
                pages.add(new Target("Achievements","Your progress and unlocked rewards",()->show(nucleus(KcaNucleusSettings.achievements(),this))));
                if(KcaEdition.HAS_HUD)pages.add(new Target("HUD layout editor","Position and resize overlays",()->MoveHudScreen.open(this)));
            }
            case 2 -> {
                pages.add(new Target("Purple Pad Timer","Timer appearance and position",()->dungeon(false)));
                pages.add(new Target("Secrets and rooms","Run reports and fewest-secrets messages",()->dungeon(true)));
                pages.add(new Target("Dungeon records","Floor personal bests and fastest splits",()->{var next=new KcaMenu(Page.DUNGEONS,this);next.records=true;show(next);}));
                pages.add(new Target("Dungeon misc","Ragnarock strength and countdown",()->show(new SettingsPage(this,2,"Dungeon misc"))));
            }
            case 3 -> {
                pages.add(new Target("Party commands","Commands, aliases and replies",()->show(chatScreen(this,false))));
                pages.add(new Target("Command shortcuts","Chat aliases and keyboard shortcuts",()->show(chatScreen(this,true))));
            }
            case 4 -> {
                pages.add(new Target("Crimson swipes","Swipe range guide",()->show(new SettingsPage(this,4,"Crimson swipes"))));
                pages.add(new Target("Crimson artwork","View the branch portrait and artist credits",()->show(kuudraScreen(this))));
            }
        }
        return pages;
    }
    private final BranchCanvas canvas=new BranchCanvas(this);
    private DiamondControl[] railStops={};
    private SectionRail railTrack;
    private long railClock;
    void resumeNavigation(){canvas.settle();railClock=0;edgeDirection=0;}
    int mapInitial(){return cluster?selectedBranch:-1;}
    Identifier mapIcon(int i){return branchIcon(i);}
    FanArt mapArt(){return artwork();}
    void mapPortrait(){openCredits();}
    List<String> mapNames(int i){return pages(i).stream().map(t->t.name()).toList();}
    Identifier mapLeafIcon(int i,int j){
        String key=SECTION_ICONS[i][j];
        return key.startsWith("item/")?Identifier.withDefaultNamespace("textures/"+key+".png"):DiamondControl.texture(key);
    }
    void mapOpen(int i,String label){
        selectedBranch=i;cluster=true;
        for(var t:pages(i))if(t.name.equals(label)){openTarget(t);return;}
    }
    private boolean cluster;
    String picked="";
    int railStart=-1;
    private int railLimit,railLeft,railRiseX;
    private static final Identifier HOME_ICON=DiamondControl.texture("home_glyph");
    private static final Identifier WORDMARK=DiamondControl.texture("wordmark");
    private final Identifier[] portraits=new Identifier[5];
    private static final String[][] SECTION_ICONS={
        {"dwarven_metal_detector","wishing_compass","item/name_tag","item/clock_00","crystal","item/bell","high_class_archfiend_dice","melody_hair","style"},
        {"play","item/brush","rift_trophy_lazy_living","bell","rarity","trophy","item/glow_item_frame"},
        {"pad","treasure_talisman","record","ragnarock"},{"commands","alias"},{"flames","kuudramark"}
    };
    private Identifier branchIcon(int i){
        if(portraits[i]!=null)return portraits[i];
        var art=FanArt.branch(i);
        portraits[i]=art.visible()?art.diamond:DiamondControl.texture(switch(i){
            case 0->"alloy";case 1->"precursor_gear";case 2->"hyperion";case 3->"party_chat";default->"kuudra";
        });
        return portraits[i];
    }
    private void openTarget(Target t){
        picked=t.name;t.open.run();
    }
    private void tile(int x,int y,int r,String label,Identifier texture,float vEnd,int caption,boolean selected,Runnable action){
        branchWidgets.add(addRenderableWidget(new DiamondControl(x,y,r,2*r,label,texture,vEnd,caption,false,()->selected,action)));
    }
    private void detailRail(){
        var list=pages(selectedBranch);
        if(selectedBranch==0)list.removeIf(t->t.name.equals("NPC highlights"));
        String branch=selectedBranch==3?"Chat":category();
        int badgeRight=31, labelWidth=(int)Math.ceil(MenuType.width(branch,8.5f))+6;
        int y=windowH-17,start=badgeRight+4+labelWidth+15,end=windowW-15;
        int widest=1;
        for(var section:list)widest=Math.max(widest,(int)Math.ceil(MenuType.width(section.name,6.6f))+6);
        int count=Math.clamp((end-start)/widest,1,list.size()),cell=(end-start)/count;
        railRiseX=-1;railLeft=start;railLimit=list.size()-count;
        if(railStart<0){
            int chosen=0;
            for(int i=0;i<list.size();i++)if(((BrowseDetail)this).matches(list.get(i).name)){chosen=i;break;}
            railStart=Math.clamp(chosen-count/2,0,railLimit);
        }else railStart=Math.min(railStart,railLimit);
        tile(17,y,12,"",branchIcon(selectedBranch),1,DiamondControl.INSIDE,false,()->show(categoryHome(selectedBranch)));
        branchWidgets.add(pill(branch,badgeRight+3,y-7,labelWidth,14,nodeColor(selectedBranch),false,()->show(categoryHome(selectedBranch))));
        for(int i=0;i<count;i++){
            var t=list.get(i+railStart);
            boolean selected=((BrowseDetail)this).matches(t.name);
            if(selected)railRiseX=start+cell*i+cell/2;
            branchWidgets.add(addRenderableWidget(new DiamondControl(start+cell*i+cell/2,y,5,cell,t.name,null,1,0,true,
                ()->selected,()->{
                    picked=t.name;
                    KcaMenu root=categoryHome(selectedBranch);root.railStart=railStart;root.picked=t.name;
                    for(var page:root.pages(selectedBranch))if(page.name.equals(t.name)){root.openTarget(page);return;}
                })));
        }
        railStops=branchWidgets.stream().filter(w->w instanceof DiamondControl d && d.rail()).toArray(DiamondControl[]::new);
        if(railLimit>0){
            branchWidgets.add(pill("‹",start-13,y-9,13,21,KcaTheme.PETAL,false,()->scrollRail(-1)));
            branchWidgets.add(pill("›",end,y-9,16,21,KcaTheme.PETAL,false,()->scrollRail(1)));
        }
    }
    private int edgeDirection;
    private long edgeDue;
    private void railEdge(int mx,int my,long now){
        int x=mx-windowX,y=my-bodyY();
        int dir=0;
        if(gesture==0 && y>=windowH-31 && y<windowH-4){
            if(x>=windowW-16 && x<windowW && railStart<railLimit)dir=1;
            else if(x>=railLeft-14 && x<railLeft && railStart>0)dir=-1;
        }
        if(dir!=edgeDirection){edgeDirection=dir;edgeDue=now+280_000_000L;}
    }
    @Override public void tick(){
        super.tick();
        if(edgeDirection==0 || !detail())return;
        long now=System.nanoTime();
        if(!query.isBlank() || gesture!=0){edgeDirection=0;return;}
        if(now>=edgeDue){scrollRail(edgeDirection);edgeDue=now+185_000_000L;}
    }
    private void scrollRail(int delta){
        int next=Math.clamp(railStart+delta,0,railLimit);
        if(next==railStart){edgeDirection=0;return;}
        railStart=next;
        for(var widget:branchWidgets)removeWidget(widget);
        branchWidgets.clear();detailRail();
        for(var widget:branchWidgets)widget.setPosition(windowX+widget.getX(),bodyY()+widget.getY());
    }
    private void indexSearch(){
        var branches=new HashMap<String,Integer>();
        for(int i=0;i<5;i++)if(KcaEdition.includesNode(i)){
            for(var page:pages(i))branches.put(page.name,i);
        }
        var indexed=new HashSet<String>();
        for(var hit:SettingsSearch.INDEX){
            Integer branch=branches.get(hit.page());
            if(branch==null)continue;
            var t=new Target(hit.label(),hit.keywords(),()->{
                searchHit=hit;
                try{mapOpen(branch,hit.page());}finally{searchHit=null;}
            });
            index(t,hit.page());
            indexed.add(SettingsSearch.normalize(t.name));
        }
        for(var t:targets)if(!indexed.contains(SettingsSearch.normalize(t.name)))index(t,"");
        if(KcaEdition.CHAT)for(var e:PartyCatalog.entries)
            index(new Target("!"+e.key(),e.names()+" "+e.source()+" "+e.description(),
                ()->show(PartyScreen.commandPage(this,e))),"Party commands");
    }
    private void index(Target target,String section){
        searchable.add(new Match(target,SettingsSearch.normalize(target.name),
            SettingsSearch.normalize(target.name+" "+target.keywords+" "+section),section));
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e){
        if(search!=null && search.isFocused() && firstResult!=null && (e.key()==257 || e.key()==335)){
            firstResult.run();return true;
        }
        return super.keyPressed(e);
    }
    void clearSearch(){search.setValue("");}
    private void searchResults(){
        for(var b:results)removeWidget(b);results.clear();
        boolean searching=!query.isBlank();for(var b:branchWidgets)b.visible=!searching;

        firstResult=null;
        lastResultPage=0;
        if(!searching)return;
        if(searchable.isEmpty())indexSearch();
        String term=SettingsSearch.normalize(query);
        String[] words=term.split(" ");
        boolean command=query.stripLeading().startsWith("!");
        var found=searchable.stream().filter(m->{
            if(command && !m.target.name.startsWith("!"))return false;
            for(String word:words)if(!m.text.contains(word))return false;
            return true;
        }).sorted(Comparator.comparingInt(m->m.name.equals(term)?0:m.name.startsWith(term)?1:m.name.contains(term)?2:3)).toList();
        int cx=windowX+windowW/2,y=bodyY()+7,rows=Math.clamp((windowH-34)/25,1,9);
        lastResultPage=Math.max(0,(found.size()-1)/rows);
        resultPage=Math.clamp(resultPage,0,lastResultPage);
        int start=resultPage*rows,w=Math.min(windowW-24,322);
        for(int i=start;i<Math.min(found.size(),start+rows);i++){
            var match=found.get(i);
            var t=match.target;
            Runnable open=()->{award("kca_ui_search");t.open.run();};
            if(i==start)firstResult=open;
            String label=MenuType.fit(t.name,w-(match.section.isEmpty()?26:124),9.5f);
            String section=MenuType.fit(match.section,94,8);
            results.add(addRenderableWidget(new Button(cx-w/2,y+(i-start)*25,w,22,Component.literal(t.name),b->open.run(),l->l.get()){
                @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
                    boolean hot=isHoveredOrFocused();
                    round(g,getX(),getY(),w,22,3,hot?0xff503748:0xff302532);
                    DiamondControl.marker(g,getX()+10,getY()+11,4,hot?KcaTheme.ROSE:KcaTheme.MUTED,hot?1:0,true);
                    MenuType.draw(g,label,getX()+20,getY()+5,9.5f,hot?KcaTheme.PETAL:TEXT);
                    MenuType.draw(g,section,getX()+w-10-MenuType.width(section,8),getY()+6,8,KcaTheme.MUTED);
                }
            }));
        }
        if(found.isEmpty()){var b=button("No matching settings",cx-112,y,224,KcaTheme.MUTED,()->{});b.active=false;results.add(b);}
        if(found.size()>rows){
            int foot=y+rows*25;
            var prev=button("‹",cx-62,foot,28,KcaTheme.ROSE,()->{resultPage--;searchResults();});prev.active=start>0;results.add(prev);
            var page=button((resultPage+1)+" / "+(lastResultPage+1),cx-32,foot,64,KcaTheme.MUTED,()->{});page.active=false;results.add(page);
            var next=button("›",cx+34,foot,28,KcaTheme.ROSE,()->{resultPage++;searchResults();});next.active=resultPage<lastResultPage;results.add(next);
        }
    }
    private record SwitchLabel(String label,boolean on){}
    private static SwitchLabel state(String label,boolean enabled){return new SwitchLabel(label,enabled);}
    private Button button(SwitchLabel value,int x,int y,int w,int color,Runnable action){
        String message=value.label+" - "+(value.on?"ON":"OFF");
        if(NucleusMod.CONFIG.pillMenuSwitches)return button(message,x,y,w,color,action);
        String caption=MenuType.fit(value.label,w-24,9);
        return addRenderableWidget(new Button(x,y,w,19,Component.literal(message),b->action.run(),l->l.get()){
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float tick){
                KcaTheme.button(g,getX(),getY(),w,19,isHoveredOrFocused(),active,color);
                DiamondControl.marker(g,getX()+11,getY()+9,7,color,value.on?1:0,true);
                MenuType.draw(g,caption,getX()+22,getY()+4,9,KcaTheme.PETAL);
            }
        });
    }
    private void award(String id){
        if(minecraft.player!=null && NucleusMod.CONFIG.kcaEnabled) com.nucleus.client.Achievements.unlockFun(id);
    }
    private void openCredits(){award("kca_ui_credits");show(new CreditsScreen(this,artwork()));}
    private void cycleMenuEffects(){
        var cfg=NucleusMod.CONFIG;
        if(!cfg.menuEffects){cfg.menuEffects=true;cfg.subtleMenuEffects=false;}
        else if(cfg.subtleMenuEffects){cfg.menuEffects=false;cfg.subtleMenuEffects=false;}
        else cfg.subtleMenuEffects=true;
        award("kca_ui_effects");
        save();
    }
    private void save(){NucleusMod.CONFIG.save();RunStats.displayStamp=-1;rebuildWidgets();}
    void editTimer(Consumer<TimerConfig> edit){
        var cfg=PurplePadClient.timerConfig();edit.accept(cfg);
        try{PurplePadClient.applySettings(cfg);}catch(java.io.IOException ex){minecraft.gui.hud.getChat().addClientSystemMessage(Component.literal("Could not save timer settings."));}
        rebuildWidgets();
    }
    private void palette(String label,int value,int x,int y,int w,Consumer<Integer> set){
        int idx=0;while(idx<COLORS.length && COLORS[idx]!=value)idx++;
        int next=(idx+1)%COLORS.length;
        button(label+" - "+(idx<COLORS.length?NAMES[idx]:"Custom"),x,y,w,value,()->{NucleusMod.CONFIG.paletteVersion=Math.max(1,NucleusMod.CONFIG.paletteVersion);set.accept(COLORS[next]);save();});
    }
    private void textColor(int x,int y,int w,int kind){
        var cfg=NucleusMod.CONFIG;char code=kind==0?cfg.secretColor:kind==1?cfg.roomColor:cfg.lowestColor;
        int i=Math.max(0,TEXT_CODES.indexOf(code));var formatting=net.minecraft.ChatFormatting.getByCode(TEXT_CODES.charAt(i));
        button((kind==0?"Secrets":kind==1?"Rooms":"Fewest / kick")+" color - "+TEXT_NAMES[i],x,y,w,0xFF000000|net.minecraft.network.chat.TextColor.fromLegacyFormat(formatting).getValue(),()->{
            char next=TEXT_CODES.charAt((i+1)%TEXT_CODES.length());
            if(kind==0)cfg.secretColor=next;else if(kind==1)cfg.roomColor=next;else cfg.lowestColor=next;save();
        });
    }
    @Override public void onClose(){
        if(home() && !detail()){
            if(!query.isBlank()){search.setValue("");return;}
            if(canvas.back()){cluster=false;return;}
        }
        minecraft.gui.setScreen(parent);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float tick){if(page==Page.ROOT){g.fill(0,0,width,height,0x77000000);return;}KcaTheme.backdrop(g,width,height,page==Page.DUNGEONS?KcaTheme.Branch.DUNGEONS:KcaTheme.Branch.GENERAL);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float tick){
        int cx=width/2;
        if(page==Page.ROOT){
            int bottom=bodyY()+windowH,right=windowX+windowW;
            frameX=windowX;frameY=windowY;frameW=windowW;frameH=windowH;
            g.fill(windowX,windowY,right,bottom,CLASSIC_BODY);
            g.fill(windowX,windowY,right,bodyY(),0xff281f2b);
            g.blit(WORDMARK,windowX+6,windowY+5,windowX+26,windowY+12,0,1,0,1);
            if(detail()){
                var detail=(BrowseDetail)this;
                String name=detail.titleText();int cut=name.indexOf(" / ");
                String crumb=category()+(name.startsWith("NPC highlights")?"   /   Waypoints":"")+"   /   "+(cut<0?name:name.substring(0,cut));
                MenuType.draw(g,MenuType.fit(crumb,search.getX()-windowX-91,7.5f),windowX+66,windowY+5,7.5f,KcaTheme.MUTED);
            }
            g.fill(windowX,bodyY()-1,right,bodyY(),0xff544052);
            round(g,search.getX()-4,windowY+1,search.getWidth()+8,16,3,search.isFocused()?KcaTheme.ROSE:0xff594557);
            round(g,search.getX()-3,windowY+2,search.getWidth()+6,14,2,0xff1a151f);
            g.enableScissor(windowX+1,bodyY(),right-1,bottom-1);
            g.pose().pushMatrix();g.pose().translate(windowX,bodyY());
            KcaTheme.backdrop(g,windowW,windowH,KcaTheme.Branch.GENERAL);
            if(detail() && NucleusMod.CONFIG.menuBackground)g.fill(0,0,windowW,windowH,0x6c241b29);
            if(query.isBlank()){
                if(detail()){
                    var page=(BrowseDetail)this;
                    if(!page.sheet() && !page.dialog() && !page.history() && !page.achievements())MenuType.draw(g,page.titleText(),12,5,13,0xffeadde8);
                    g.fill(0,windowH-33,windowW,windowH,0xff27202b);
                    g.fill(0,windowH-33,windowW,windowH-32,0xff574455);
                    int baseline=windowH-17;
                    int bump=railRiseX;
                    for(var stop:railStops)if(stop.isMouseOver(mx,my)){
                        bump=stop.getX()+stop.getWidth()/2-windowX;break;
                    }
                    long now=System.nanoTime();
                    railEdge(mx,my,now);
                    float dt=railClock==0?1:Math.min(.12f,(now-railClock)*1e-9f);
                    float blend=railClock==0?1:(float)-Math.expm1(-12*dt*NucleusMod.CONFIG.menuMotionScale());
                    railClock=now;
                    railTrack=SectionRail.draw(g,railTrack,railStops,windowX,railLeft,windowW-15,baseline,bump,blend,NucleusMod.CONFIG.navigationAccent);
                }else{
                    canvas.draw(g,mx-windowX,my-bodyY());
                }
            }
            g.pose().popMatrix();g.disableScissor();
            g.fill(right-12,bottom-4,right-3,bottom-3,KcaTheme.MUTED);
            g.fill(right-8,bottom-7,right-3,bottom-6,KcaTheme.MUTED);
        }else if(page!=Page.ROOT){
            int y=52,left=Math.max(4,(width-368)/2),full=width-left*2,nav=Math.min(110,full/3);
            KcaTheme.heading(g,font,"KCA",cx,6,2);
            dev.purplepad.KcaTheme.uiCenter(g,font,page==Page.GLOBAL?"General / "+(rarity?"Item rarity":appearance?"Appearance":"Gameplay"):"Dungeons / "+(records?"Records":secrets?"Secrets and rooms":"Purple Pad Timer"),cx,30,accent());
            int h=footerY()-6-(y-4);
            if(page==Page.DUNGEONS){
                if(!embedded())TimerSettingsScreen.card(g,left,46,full,h+2,KcaTheme.DUNGEON_EDGE,KcaTheme.DUNGEON_INK);
                dev.purplepad.KcaTheme.uiCenter(g,font,RunStats.locationLabel(),cx,footerY()+21,KcaTheme.DUNGEON_BLUE);
            }else{
                if(!embedded())TimerSettingsScreen.card(g,left,46,full,h+2,KcaTheme.EDGE,0xFF100D12);
                if(rarity && rarityEditor!=null)rarityEditor.preview(g,left+8,full-16,footerY());
            }
        }
        super.extractRenderState(g,mx,my,tick);
    }
}
