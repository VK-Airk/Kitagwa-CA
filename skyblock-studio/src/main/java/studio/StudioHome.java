package studio;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One home per Studio session. Keep the catalog draft while visiting other tools. */
final class StudioHome extends Screen {
    private static final int GOLD=0xffffce78, AQUA=0xff7fe0d2;
    private int left,top,panelWidth,panelHeight,inset,columnWidth,gutter,header,heading,rowGap,rowHeight;
    private StudioScreen catalog;
    private final ItemStack brush=new ItemStack(Items.BRUSH);

    StudioHome(){super(Component.literal("SkyBlock Studio"));}

    private void items(){
        if(catalog==null)catalog=new StudioScreen(this);
        minecraft.gui.setScreen(catalog);
    }
    @Override protected void init(){
        panelWidth=Math.min(width-16,Math.clamp(width*3/4,396,532));
        inset=panelWidth>=450?17:10;
        gutter=panelWidth>=450?14:8;
        columnWidth=(panelWidth-inset*2-gutter)/2;
        panelWidth=columnWidth*2+inset*2+gutter;
        header=height<280?38:48;
        heading=height<280?23:30;
        rowGap=height<280?5:8;
        rowHeight=Math.min(62,(height-16-header-heading-inset-rowGap*2)/3);
        panelHeight=header+heading+3*rowHeight+2*rowGap+inset;
        left=(width-panelWidth)/2;
        top=(height-panelHeight)/2;
        addRenderableWidget(new HomeButton(left+panelWidth-inset-22,top+(header-20)/2,22,20,
            "Close","",null,0xffd1dbe7,this::onClose));
        tile(0,0,"Items & displays","Browse models and dyes","Models and dyes",Items.DIAMOND_SWORD,this::items);
        tile(0,1,"Mannequins","Choose skins, outfits and poses","Skins and poses",Items.ARMOR_STAND,()->minecraft.gui.setScreen(new ActorScreen(this)));
        tile(0,2,"Animals","Spawn animals with ranks","Names and ranks",Items.PIG_SPAWN_EGG,()->minecraft.gui.setScreen(new AnimalScreen(this)));
        tile(1,0,"Scene editor","Edit props, actors and holograms","Edit nearby objects",Items.WRITABLE_BOOK,()->minecraft.gui.setScreen(new SceneScreen(this)));
        tile(1,1,"Player ranks","Set ranks for online players","Online players",Items.NAME_TAG,()->minecraft.gui.setScreen(new RankScreen(this)));
        tile(1,2,"Camera & controls","Screenshots, chat and key binds","Shots, chat, keys",Items.SPYGLASS,()->minecraft.gui.setScreen(new StudioCamera(this)));
    }
    private void tile(int col,int row,String label,String description,String compact,Item icon,Runnable action){
        int x=left+inset+col*(columnWidth+gutter),y=top+header+heading+row*(rowHeight+rowGap);
        int space=columnWidth-iconArea()-12;
        String line=font.width(description)<=space?description:compact;
        addRenderableWidget(new HomeButton(x,y,columnWidth,rowHeight,label,line,new ItemStack(icon),col==0?GOLD:AQUA,action));
    }
    private int iconArea(){return columnWidth>=205?48:columnWidth>=160?36:30;}
    private void icon(GuiGraphicsExtractor g,ItemStack stack,int cx,int cy,int size){
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate(cx-size/2,cy-size/2);
        pose.scale(size/16f,size/16f);
        g.item(stack,0,0);
        pose.popMatrix();
    }
    private void section(GuiGraphicsExtractor g,String title,int x,int color){
        int y=top+header+(heading-8)/2;
        g.text(font,title,x,y,color,false);
        g.fill(x+font.width(title)+8,y+4,x+columnWidth,y+5,0xff394756);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fillGradient(0,0,width,height,0x80212a3b,0xac090e18);
        g.fill(left-2,top+3,left+panelWidth+2,top+panelHeight+4,0x6904070d);
        g.fill(left,top,left+panelWidth,top+panelHeight,0xff121924);
        g.fill(left,top,left+panelWidth,top+header,0xff1b2533);
        g.outline(left,top,panelWidth,panelHeight,0xff465466);
        g.fill(left+1,top+header-1,left+panelWidth-1,top+header,0xff344151);
        int mid=top+header/2;
        icon(g,brush,left+inset+10,mid,header>=48?24:20);
        var pose=g.pose();
        pose.pushMatrix();pose.translate(left+inset+30,mid-6);
        pose.scale(1.5f,1.5f);
        g.text(font,"SkyBlock Studio",0,0,0xfff7f9ff);
        pose.popMatrix();
        section(g,"CREATE",left+inset,GOLD);
        section(g,"MANAGE",left+inset+columnWidth+gutter,AQUA);
    }
    private final class HomeButton extends Button {
        private final String description;
        private final ItemStack icon;
        private final int accent;
        HomeButton(int x,int y,int w,int h,String title,String description,ItemStack icon,int accent,Runnable action){
            super(x,y,w,h,Component.literal(title),b->action.run(),DEFAULT_NARRATION);
            this.description=description;this.icon=icon;this.accent=accent;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight(),mid=y+h/2;
            boolean hot=isHoveredOrFocused();
            int fill=hot?(accent==GOLD?0xff373229:0xff203a40):0xff212c3b;
            g.fill(x,y,x+w,y+h,fill);
            g.outline(x,y,w,h,hot?accent:0xff364454);
            if(icon==null){
                for(int i=-4;i<=4;i++){
                    g.fill(x+w/2+i-1,mid+i,x+w/2+i+1,mid+i+1,hot?0xffffffff:accent);
                    g.fill(x+w/2-i-1,mid+i,x+w/2-i+1,mid+i+1,hot?0xffffffff:accent);
                }
                return;
            }
            int area=iconArea(),textX=x+area;
            icon(g,icon,x+area/2,mid,area>=48?28:area>=36?22:18);
            int max=w-area-6;
            g.text(font,font.plainSubstrByWidth(getMessage().getString(),max),textX,mid-11,hot?accent:0xfff5f7fc);
            g.text(font,font.plainSubstrByWidth(description,max),textX,mid+3,hot?0xffeff4f7:0xffb3c3d6,false);
            if(hot)g.fill(x,y+1,x+2,y+h-1,accent);
        }
    }
    @Override public boolean isPauseScreen(){return false;}
}
