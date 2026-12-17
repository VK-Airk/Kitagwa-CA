package dev.purplepad;
import static com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE;
import com.nucleus.client.HudTint;

import com.nucleus.client.KcaNucleusSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** A live settings page in the content column of the normal Browse screen. */
public final class BrowseDetail extends KcaMenu {
    final Screen editor;
    private float zoom;
    private StudySettings study;
    private Screen content;
    private boolean advanced;
    boolean achievements(){return editor instanceof KcaNucleusSettings && "Achievements".equals(currentTitle);}
    boolean history(){return editor instanceof com.nucleus.client.RunHistoryScreen;}
    boolean sheet(){return content instanceof StudySettings;}
    boolean dialog(){return editor instanceof com.nucleus.client.RewardRotationScreen || editor instanceof SecretMessageScreen;}
    int sheetScroll(int value){int previous=scroll;scroll=value;return previous;}
    void openEditor(){
        advanced=true;content=editor;scroll=0;logicalWidth=-1;rebuildWidgets();
    }
    void openNucleusSection(KcaNucleusSettings.Tab tab){
        minecraft.gui.setScreen(new KcaNucleusSettings(KcaNucleusSettings.sections(tab).getFirst(),this));
    }
    private int scroll,maxScroll,trim,logicalWidth,logicalHeight;
    private boolean editorFocus,pressed,scrolling;
    private static boolean drawing;
    public static boolean drawing(){return drawing || MenuPopup.painting();}

    BrowseDetail(Screen page){
        super(Page.ROOT);
        editor=page;
        Screen prior=Minecraft.getInstance().gui.screen();
        selectedBranch=prior instanceof KcaMenu menu?menu.branchIndex():0;
        if(prior instanceof KcaMenu previous){
            inheritArtwork(previous);picked=previous.picked;railStart=previous.railStart;
        }
        if(page instanceof KcaMenu menu)selectedBranch=menu.branchIndex();
        else if(page instanceof KcaNucleusSettings settings)selectedBranch=settings.browseTitle().startsWith("General /")?1:0;
        else if(page instanceof com.nucleus.client.RunHistoryScreen)selectedBranch=0;
        else if(KcaEdition.CHAT && page instanceof PartyScreen)selectedBranch=3;
        else if(KcaEdition.KUUDRA && page instanceof KuudraScreen)selectedBranch=4;
        else if(page instanceof SettingsPage nativePage)selectedBranch=nativePage.branch;
        else if(page instanceof DamageSettingsScreen)selectedBranch=1;
        else if(page instanceof SecretMessageScreen || page instanceof TimerSettingsScreen)selectedBranch=2;
        // Record pages share the Speedruns breadcrumb but supply their own tabs.
        if(history()){content=editor;return;}
        String name=titleText().split(" / ",2)[0];
        var hit=prior instanceof KcaMenu m?m.searchHit:null;
        boolean deep=hit==null && (page instanceof KcaNucleusSettings n && n.hasSearchTarget() || prior instanceof KcaMenu m && !m.query.isBlank());
        if(page instanceof SettingsPage || name.equals("Speedruns") || name.equals("CN Gambling") || !deep && !(prior instanceof BrowseDetail previous && previous.advanced && previous.editor==page))study=StudySettings.create(this,name);
        if(study instanceof CnGamblingSettings cn && page instanceof KcaNucleusSettings settings)cn.tab=settings.gamblingTab();
        if(hit!=null && study!=null && hit.page().equals(name)){
            study.tab=hit.tab();
            study.focusLabel=hit.label();
            if(study instanceof CnGamblingSettings cn && hit.effect()>=0)cn.effects=hit.effect();
        }
        content=study==null?editor:study;
    }
    public void showRunTab(int index){
        if(study==null || !study.section.equals("Speedruns"))return;
        study.tab=index;scroll=0;logicalWidth=-1;
    }
    String titleText(){
        if(editor instanceof com.nucleus.client.RunHistoryScreen records)return records.locationTitle();
        if(editor instanceof KcaMenu menu)return menu.locationTitle();
        if(study!=null && study.section.equals("Speedruns"))return "Speedruns / "+com.nucleus.client.RunHistoryScreen.TABS[study.tab];
        if(editor instanceof KcaNucleusSettings settings){
            String path=settings.browseTitle();return path.substring(path.indexOf(" / ")+3);
        }
        return editor.getTitle().getString();
    }
    boolean matches(String name){
        String title=currentTitle==null?titleText():currentTitle;
        if(name.equals("Waypoints") && title.startsWith("NPC highlights"))return true;
        if(editor instanceof KcaMenu || editor instanceof KcaNucleusSettings)return title.equalsIgnoreCase(name) || title.startsWith(name+" /");
        if(editor instanceof SettingsPage)return name.equals(title);
        if(editor instanceof com.nucleus.client.RewardRotationScreen)return name.equals("CN Gambling");
        if(editor instanceof com.nucleus.client.RunHistoryScreen)return name.equals("Speedruns");
        if(editor instanceof SecretMessageScreen)return name.equals("Secrets and rooms");
        return name.equals(picked) || name.equalsIgnoreCase(title);
    }
    private String currentTitle;
    private java.util.List<String> counterPreview=java.util.List.of();
    private String template;
    private boolean simpleMode;
    private int colorPair,counterWidth;
    private int previewKind(){
        if(editor instanceof KcaMenu menu && menu.pageForPreview())return 1;
        if(editor instanceof KcaNucleusSettings && currentTitle!=null){
            if(currentTitle.startsWith("Speedruns"))return 2;
            if(currentTitle.startsWith("Waypoints"))return 3;
        }
        return 0;
    }
    private void drawPreview(GuiGraphicsExtractor g){
        int kind=previewKind();
        if(kind==0)return;
        int x=left(),y=bodyY()+17,w=right()-x,h=24;
        KcaMenu.round(g,x,y,w,h,2,0xf32a222e);
        MenuType.draw(g,"HUD preview",x+6,y+8,8,KcaTheme.MUTED);
        int center=x+(w+52)/2;
        var cfg=com.nucleus.NucleusMod.CONFIG;
        if(kind==1){
            int colors=(cfg.secretColor<<16)|cfg.roomColor;
            if(template!=RunStats.messageTemplate || simpleMode!=RunStats.simple || colors!=colorPair){
                template=RunStats.messageTemplate;simpleMode=RunStats.simple;colorPair=colors;
                counterPreview=RunHudEditor.sample();counterWidth=counterPreview.stream().mapToInt(font::width).max().orElse(0);
            }
            float z=Math.min(.87f,(w-68f)/Math.max(1,counterWidth+12));
            int ww=Math.round((counterWidth+12)*z),hh=Math.round((counterPreview.size()*(font.lineHeight+1)+(simpleMode?0:8))*z);
            RunHudEditor.paint(g,font,counterPreview,center-ww/2,y+(h-hh)/2,ww,hh,z);
        }else{
            String sample=kind==2?"Nucleus Run  1:24.50":"Jungle Temple  ·  42m";
            int color=kind==2?cfg.nucleusAccent:cfg.waypoint1Color;
            int sw=font.width(sample),left=center-sw/2;
            HudTint.backdrop(g,left-4,y+5,left+sw+4,y+19);
            g.text(font,sample,left,y+8,0xff000000|color,true);
        }
    }
    private int left(){return windowX+7;}
    private int right(){return windowX+windowW-7;}
    private int top(){return sheet() || dialog() || history() || achievements()?bodyY()+1:bodyY()+(previewKind()==0?24:44);}
    private int bottom(){return bodyY()+windowH-35;}
    @Override protected void init(){
        currentTitle=titleText();super.init();
        int available=Math.max(1,right()-left());
        // Preserve native size whenever the controls fit. Use one factor for both axes.
        boolean rotation=editor instanceof com.nucleus.client.RewardRotationScreen;
        zoom=Math.min(1f,available/(sheet() || history() || achievements()?565f:rotation?264f:editor instanceof KcaMenu?300f:425f));
        if(history() || study!=null && study.section.equals("Speedruns"))
            zoom=Math.min(zoom,Math.max(1,bottom()-top())/268f);
        if(achievements())zoom=Math.min(zoom,Math.max(1,bottom()-top())/239f);
        if(editor instanceof SettingsPage && selectedBranch==1)
            zoom=Math.min(zoom,Math.max(1,bottom()-top())/190f);
        int dialogHeight=rotation?192:SecretMessageScreen.H;
        if(dialog())zoom=Math.min(1f,Math.min(available/(rotation?290f:(float)SecretMessageScreen.W),(bottom()-top())/(float)dialogHeight));
        int w=Math.round(available/zoom);
        trim=editor instanceof KcaMenu || editor instanceof KcaNucleusSettings || KcaEdition.CHAT && editor instanceof PartyScreen || KcaEdition.KUUDRA && editor instanceof KuudraScreen?42:0;
        if(sheet())trim=0;
        int visible=Math.max(1,(int)Math.floor((bottom()-top())/zoom));
        int h=achievements()?visible+trim:sheet() || dialog()?visible:Math.max(history()?235:rotation?180:270,visible+trim);
        maxScroll=Math.max(0,h-visible-trim);scroll=Math.min(scroll,maxScroll);
        if(w!=logicalWidth || h!=logicalHeight){
            logicalWidth=w;logicalHeight=h;content.init(w,h);
        }
    }
    net.minecraft.client.gui.navigation.ScreenRectangle contentClipRect(){
        return new net.minecraft.client.gui.navigation.ScreenRectangle(left(),top(),right()-left(),bottom()-top());
    }
    private double localX(double x){return (x-left())/zoom;}
    private double localY(double y){return (y-top())/zoom+trim+scroll;}
    private MouseButtonEvent local(MouseButtonEvent e){return new MouseButtonEvent(localX(e.x()),localY(e.y()),e.buttonInfo());}
    private boolean inside(double x,double y){return query.isBlank() && x>=left() && x<right() && y>=top() && y<bottom();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        currentTitle=titleText();
        super.extractRenderState(g,mx,my,dt);
        if(!query.isBlank())return;
        if(sheet()){maxScroll=Math.max(0,study.neededHeight()-logicalHeight);scroll=Math.min(scroll,maxScroll);}
        else drawPreview(g);
        g.nextStratum();
        g.enableScissor(left(),top(),right(),bottom());
        var pose=g.pose();pose.pushMatrix();drawing=true;
        try{
            pose.translate(left(),top());pose.scale(zoom,zoom);pose.translate(0,-trim-scroll);
            int ex=(int)localX(mx),ey=(int)localY(my);
            content.extractRenderState(g,ex,ey,dt);
            g.extractDeferredElements(ex,ey,dt);
        }finally{drawing=false;pose.popMatrix();g.disableScissor();}
        if(maxScroll>0){
            int track=bottom()-top(),thumb=thumbSize();
            int y=top()+scroll*(track-thumb)/maxScroll;
            g.fill(right()+1,top(),right()+4,bottom(),0xff282e38);
            g.fill(right()+1,y,right()+4,y+thumb,0xff8a92a0);
        }
    }
    private int thumbSize(){int track=bottom()-top();return Math.max(9,Math.round(track*track/(track+maxScroll*zoom)));}
    private void scrub(double y){int range=bottom()-top()-thumbSize();if(range>0)scroll=Math.clamp((int)Math.round((y-top()-thumbSize()*.5)*maxScroll/range),0,maxScroll);}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        scrolling=query.isBlank() && maxScroll>0 && e.x()>=right() && e.x()<right()+6 && e.y()>=top() && e.y()<bottom();
        if(scrolling){scrub(e.y());return true;}
        editorFocus=inside(e.x(),e.y());
        if(editorFocus){setFocused(null);pressed=content.mouseClicked(local(e),twice);return true;}
        content.setFocused(null);return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(scrolling){scrub(e.y());return true;}
        return pressed?content.mouseDragged(local(e),dx/zoom,dy/zoom):super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(scrolling){scrolling=false;return true;}
        if(pressed){pressed=false;return content.mouseReleased(local(e));}
        return super.mouseReleased(e);
    }
    @Override public void mouseMoved(double x,double y){super.mouseMoved(x,y);if(inside(x,y))content.mouseMoved(localX(x),localY(y));}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(!inside(x,y))return super.mouseScrolled(x,y,dx,dy);
        if(content.mouseScrolled(localX(x),localY(y),dx,dy))return true;
        int next=Math.clamp(scroll-(int)Math.round(dy*20),0,maxScroll);boolean changed=next!=scroll;scroll=next;return changed;
    }
    @Override public boolean keyPressed(KeyEvent e){if(sheet() && study instanceof CnGamblingSettings cn && cn.captureKey(e))return true;
        if(e.key()==KEY_ESCAPE && (sheet() || advanced || !query.isBlank())){onClose();return true;}
        return editorFocus?content.keyPressed(e):super.keyPressed(e);}
    @Override public boolean keyReleased(KeyEvent e){return editorFocus?content.keyReleased(e):super.keyReleased(e);}
    @Override public boolean charTyped(CharacterEvent e){return editorFocus?content.charTyped(e):super.charTyped(e);}
    @Override public void tick(){super.tick();content.tick();}
    @Override public void added(){super.added();editor.added();}
    @Override public void removed(){if(study!=null)study.flushVolume();editor.removed();super.removed();}
    @Override public boolean isPauseScreen(){return editor.isPauseScreen();}
    @Override public void onClose(){
        if(!query.isBlank()){clearSearch();return;}
        if(sheet() && study.dismissChoices())return;
        if(advanced && study!=null){advanced=false;content=study;logicalWidth=-1;scroll=0;rebuildWidgets();return;}
        editor.onClose();
    }
}
