package dev.purplepad;

import com.nucleus.NucleusMod;
import com.nucleus.client.KcaChat;
import com.nucleus.client.HollowsNotices;
import com.nucleus.client.HollowsTrades;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Shared message composer. Drafts survive tab switches, but only Save changes settings. */
public final class SecretMessageScreen extends Screen {
    static final int W=396,H=244;
    private static final int INNER=W-36;
    private static final int[] PALETTE={0,0x0000aa,0x00aa00,0x00aaaa,0xaa0000,0xaa00aa,0xffaa00,0xaaaaaa,
        0x555555,0x5555ff,0x55ff55,0x55ffff,0xff5555,0xff55ff,0xffff55,0xffffff};
    private static final String[][] KEYS={{"name","secrets","rooms","solo","shared","deaths"},
        {"metric","names","count"},{"name","runs"},{"strength","time"},{"player","coords"},{"player","coords","drop"},
        {"tool","keeper","coords","player"},{"player","coords"},{"player","coords"},{"player","coords"}};
    private static final String[] DEFAULT={SecretMessage.DEFAULT_TEMPLATE,ClearReport.DEFAULT_LOWEST,RunStats.DEFAULT_KICK,
        CombatRules.RAG_DEFAULT,"I'm at Bal! {coords}","I dropped {drop}!",HollowsNotices.MISSING,
        HollowsNotices.EGG,HollowsNotices.SPAWN,HollowsNotices.ARRIVAL};
    private final Screen parent;
    private final String[] drafts;
    private final String[] tabs;
    private boolean kick=RunStats.suggestKick,mage=RunStats.suggestMage,refocus;
    private int tab,top,left,limit;
    private MessageDraft draft;
    private EditBox field;
    private java.util.List<net.minecraft.util.FormattedCharSequence> lines;
    private String activeColor="";

    SecretMessageScreen(Screen parent){this(parent,0);}
    static SecretMessageScreen rag(Screen parent){return new SecretMessageScreen(parent,3);}
    public static SecretMessageScreen party(Screen parent,boolean rare){return new SecretMessageScreen(parent,rare?5:4);}
    static SecretMessageScreen hollows(Screen parent){return new SecretMessageScreen(parent,6);}
    private boolean partyTab(){return tab==4 || tab==5;}
    private SecretMessageScreen(Screen parent,int tab){
        super(Component.literal(tab<3?"Secrets message":tab==3?"Rag message":tab>=6?"Local messages":"Party messages"));
        this.parent=parent;
        this.tab=tab;
        var cfg=NucleusMod.CONFIG;
        drafts=new String[]{RunStats.messageTemplate,RunStats.lowestTemplate,RunStats.kickTemplate,cfg.ragMessage,cfg.balPartyText,cfg.rarePartyText,
            cfg.missingToolText,cfg.eggText,cfg.balSpawnText,cfg.balArrivalText};
        tabs=tab<3?new String[]{"Player rows","Fewest","Kick prompt"}:tab==3?new String[0]:partyTab()?new String[]{"Bal arrival","Rare drops"}
            :new String[]{"Missing tool","Egg accepted","Bal spawn","Bal arrival"};
    }
    private void save(){
        var cfg=NucleusMod.CONFIG;
        if(tab<3){
            RunStats.messageTemplate=drafts[0].strip();
            RunStats.lowestTemplate=drafts[1].isBlank()?DEFAULT[1]:drafts[1].strip();
            RunStats.kickTemplate=drafts[2].isBlank()?DEFAULT[2]:drafts[2].strip();
            if(kick!=RunStats.suggestKick || mage!=RunStats.suggestMage)RunStats.clearStreak();
            RunStats.suggestKick=kick;RunStats.suggestMage=mage;
            RunStats.saveOptions();
        }else{
            if(tab==3)cfg.ragMessage=drafts[3].equals(DEFAULT[3])?"":drafts[3].strip();
            else if(tab>=6){
                cfg.missingToolText=drafts[6]; cfg.eggText=drafts[7];
                cfg.balSpawnText=drafts[8]; cfg.balArrivalText=drafts[9];
            }
            else{cfg.balPartyText=drafts[4].strip();cfg.rarePartyText=drafts[5].strip();}
            cfg.save();
        }
        onClose();
    }
    private void refresh(){
        String value=drafts[tab];
        String low="§"+NucleusMod.CONFIG.lowestColor;
        String sample=switch(tab){
            case 0 -> RunStats.sampleLine(value,false,RunStats.simple);
            case 1 -> low+String.join("\n"+low,RunStats.sampleLowest(value));
            case 2 -> low+RunStats.kickText(value,"Alex")+" [Kick Alex]";
            case 3 -> KcaChat.PREFIX+CombatRules.ragMessage(value,988);
            case 6,7,8,9 -> KcaChat.PREFIX+HollowsNotices.format(DEFAULT[tab],value,
                tab==6?HollowsTrades.Keeper.DIAMOND:null,"Alex","615 96 312");
            default -> value.replace("{player}","Alex").replace("{coords}","157 64 321").replace("{drop}","Bal Pet");
        };
        lines=font.split(Component.literal(sample),INNER-16);
    }
    private void changed(){
        drafts[tab]=draft.template();
        refresh();
    }
    private void paint(char code){
        int pos=field.getCursorPosition();
        String selection=field.getHighlighted();
        int start=field.getValue().startsWith(selection,pos)?pos:pos-selection.length();
        draft.paint(start,start+selection.length(),code);
        changed();refocus=true;
    }
    private void insert(String key){
        String token=MessageDraft.token(key);
        if(field.getValue().length()-field.getHighlighted().length()+token.length()<=limit)field.insertText(token);
        refocus=true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        boolean used=super.mouseClicked(event,twice);
        if(refocus){refocus=false;setFocused(field);field.setFocused(true);}
        return used;
    }
    private Button button(int x,int y,int w,String label,int color,Runnable action){
        return addRenderableWidget(new TimerSettingsScreen.PixelButton(left+x,top+y,w,17,label,color,b->action.run()));
    }
    private void palette(int y){
        for(int i=0;i<16;i++){
            char code=Character.forDigit(i,16);
            String name=ChatFormatting.getByCode(code).name().toLowerCase(java.util.Locale.ROOT).replace('_',' ');
            int rgb=PALETTE[i];
            addRenderableWidget(new Button(left+i*17,top+y,17,17,Component.literal(name),b->paint(code),l->l.get()){
                @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
                    int x=getX(),t=getY();
                    if(isHoveredOrFocused() || activeColor.length()>1 && activeColor.charAt(1)==code)KcaTheme.rounded(g,x,t,17,17,3,KcaTheme.PETAL);
                    KcaTheme.rounded(g,x+2,t+2,13,13,2,0xff000000|rgb);
                }
            }).setTooltip(Tooltip.create(Component.literal(name)));
        }
        button(276,y,37,"Bold",KcaTheme.ROSE,()->paint('l'));
        button(317,y,43,"Plain",KcaTheme.MUTED,()->paint('r'));
    }
    @Override protected void init(){
        left=(width-INNER)/2;top=(height-H)/2;
        for(int i=0;i<tabs.length;i++){
            int index=(tab<3?0:partyTab()?4:6)+i,w=(INNER+4)/tabs.length;
            addRenderableWidget(KcaTheme.tab(tabs[i],left+i*w,top+30,w-4,tab==index,KcaTheme.ROSE,()->{tab=index;rebuildWidgets();}));
        }
        String value=drafts[tab];
        draft=new MessageDraft(value==null || (!partyTab() && value.isBlank())?DEFAULT[tab]:value,!partyTab(),KEYS[tab]);
        field=addRenderableWidget(new EditBox(font,left+5,top+60,INNER-10,10,getTitle()));
        field.setBordered(false);
        limit=Math.max(draft.text().length(),partyTab()?220:tab==3?96:SecretMessage.MAX_LENGTH);
        field.setMaxLength(limit);
        field.setValue(draft.text());
        field.setHint(Component.literal(partyTab()?"Empty message disables this announcement":"Use default message"));
        field.setResponder(s->{if(!s.equals(draft.text())){draft.edit(s,field.getCursorPosition());changed();}});
        field.addFormatter((s,offset)->sink->{
            for(int i=0;i<s.length();){
                int cp=s.codePointAt(i);
                String style=draft.styleAt(offset+i);
                Style ink=Style.EMPTY;
                if(!style.isEmpty() && style.charAt(1)<='f'){
                    // Lift very dark inks in the input only. The sample uses Minecraft's exact colors.
                    int rgb=PALETTE[Character.digit(style.charAt(1),16)];
                    ink=ink.withColor(rgb==0?0x666666:rgb);
                }
                if(!sink.accept(i,ink,cp))return false;
                i+=Character.charCount(cp);
            }
            return true;
        });
        setInitialFocus(field);
        int x=40;
        for(var key:KEYS[tab]){
            int w=Math.min(78,(INNER-36)/KEYS[tab].length-4);
            button(x,79,w,MessageDraft.label(key),KcaTheme.ROSE,()->insert(key));
            x+=w+4;
        }
        if(!partyTab())palette(102);
        if(tab==2){
            button(0,188,178,"65/35 kick prompt "+(kick?"on":"off"),KcaTheme.ROSE,()->{kick=!kick;rebuildWidgets();})
                .setTooltip(Tooltip.create(Component.literal("Offer a kick after four consecutive lowest scores. Secrets count for 65% and rooms for 35%. Mages are excluded.")));
            button(182,188,178,"Mage BR prompt "+(mage?"on":"off"),KcaTheme.ROSE,()->{mage=!mage;rebuildWidgets();})
                .setTooltip(Tooltip.create(Component.literal("Offer a kick after four completed runs where blood took over 25 seconds with the same sole Mage.")));
        }
        button(0,212,82,"Default",KcaTheme.MUTED,()->{drafts[tab]=DEFAULT[tab];rebuildWidgets();refocus=true;});
        button(190,212,82,"Cancel",KcaTheme.MUTED,this::onClose);
        button(278,212,82,"Save",KcaTheme.ROSE,this::save);
        refresh();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float t){
        if(!(minecraft.gui.screen() instanceof MenuPopup))KcaTheme.backdrop(g,width,height,KcaTheme.Branch.DUNGEONS);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float t){
        KcaTheme.rounded(g,left-10,top+8,INNER+26,H-8,6,0x770d0911);
        KcaTheme.rounded(g,left-13,top+3,INNER+26,H-8,6,0xff997888);
        KcaTheme.rounded(g,left-12,top+4,INNER+24,H-10,5,0xff2f2634);
        MenuType.draw(g,getTitle().getString(),left,top+9,15,KcaTheme.PETAL);
        if(tab==3)MenuType.draw(g,"Only you see this message after a successful cast.",left,top+33,10,KcaTheme.PETAL);
        KcaTheme.rounded(g,left,top+54,INNER,20,3,field.isFocused()?KcaTheme.ROSE:0xff88647c);
        KcaTheme.rounded(g,left+1,top+55,INNER-2,18,2,0xff19141e);
        MenuType.draw(g,"Insert",left,top+82,9,KcaTheme.PETAL);
        if(partyTab())MenuType.draw(g,"Party chat uses plain text. This preview sends nothing.",left,top+105,9,KcaTheme.PETAL);
        else MenuType.draw(g,"Select text to change its color, or pick a color and type.",left,top+123,9,KcaTheme.PETAL);
        int y0=partyTab()?122:138,bottom=tab==2?183:204;
        KcaTheme.panel(g,left,top+y0,INNER,bottom-y0);
        MenuType.draw(g,"Preview",left+8,top+y0+4,8,KcaTheme.ROSE);
        int lineY=y0+17;
        for(var line:lines){
            if(lineY+font.lineHeight>bottom)break;
            g.text(font,line,left+8,top+lineY,0xffffffff,true);lineY+=font.lineHeight+1;
        }
        activeColor=draft.current(field.getCursorPosition());
        super.extractRenderState(g,x,y,t);
    }
    @Override public void onClose(){MenuPopup.close(parent);}
    @Override public boolean isPauseScreen(){return false;}
}