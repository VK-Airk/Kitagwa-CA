package dev.purplepad;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class KcaTheme {
    public static final int ROSE=0xFFF499B8, PETAL=0xFFFFD6E3, MAUVE=0xFFCD91B4;
    public static final int INK=0xFF201620, EDGE=0xFF88536D, MUTED=0xFFC4A6B6;
    static final int DUNGEON_INK=0xFF171B30, DUNGEON_BLUE=0xFF99B9E6, DUNGEON_EDGE=0xFF53668D;
    public static final net.minecraft.resources.Identifier SETTINGS_ICON =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","textures/precursor_gear.png");
    private KcaTheme() {}

    private static final net.minecraft.network.chat.FontDescription CONTROL_FONT =
        new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","controls"));
    private static final net.minecraft.resources.Identifier CURVE =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","textures/gui/control_curve.png");

    public static Component label(Component message){
        return message.copy().withStyle(style->style.withFont(CONTROL_FONT).withoutShadow());
    }
    public static Component label(String text){
        return label(Component.literal(text));
    }
    public static void uiText(GuiGraphicsExtractor g,Font font,String text,int x,int y,int color,boolean shadow){
        MenuType.draw(g,text,x,y-1,9f,color|0xff000000);
    }
    public static void uiCenter(GuiGraphicsExtractor g,Font font,String text,int x,int y,int color){
        MenuType.center(g,text,x,y-1,9f,color|0xff000000);
    }
    public static void uiCenter(GuiGraphicsExtractor g,Font font,Component text,int x,int y,int color){
        if(text.getSiblings().isEmpty() && text.getStyle().isEmpty())uiCenter(g,font,text.getString(),x,y,color);
        else g.centeredText(font,text,x,y,color);
    }
    public static void centeredLabel(GuiGraphicsExtractor g,Font font,Component text,int cx,int y,int color){
        if(text.getSiblings().isEmpty()){MenuType.center(g,text.getString(),cx,y-1,10,color);return;}
        Component label=label(text);
        g.text(font,label,cx-font.width(label)/2,y,color,false);
    }
    public static boolean systemButtonLabel(GuiGraphicsExtractor g,Component msg,int left,int width,int y,boolean centered,int color){
        if(!msg.getSiblings().isEmpty())return false;
        String label=MenuType.fit(msg.getString(),width,10);
        if(centered)MenuType.center(g,label,left+width/2,y-1,10,color);
        else MenuType.draw(g,label,left,y-1,10,color);
        return true;
    }
    public static void rounded(GuiGraphicsExtractor g,int x,int y,int w,int h,int radius,int color){
        if(w<=0 || h<=0 || (color>>>24)==0)return;
        int r=Math.clamp(radius,0,Math.min(w,h)/2);
        if(r==0){g.fill(x,y,x+w,y+h,color);return;}
        if(w>2*r)g.fill(x+r,y,x+w-r,y+h,color);
        if(h>2*r){
            g.fill(x,y+r,x+r,y+h-r,color);
            g.fill(x+w-r,y+r,x+w,y+h-r,color);
        }
        for(int row=0;row<2;row++){
            int top=row==0?y:y+h-r;
            for(int col=0;col<2;col++){
                int left=col==0?x:x+w-r;
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,CURVE,
                    left,top,col*64f,row*64f,r,r,64,64,128,128,color);
            }
        }
    }

    public static void heading(GuiGraphicsExtractor g, Font font, String text, int cx, int y, int scale) {
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate(cx,y);
        pose.scale(scale,scale);
        var label=Component.empty();
        if(text.equals("KCA")){
            label.append(Component.literal("K").withColor(0xEE83AC));
            label.append(Component.literal("C").withColor(0xFFAAC8));
            label.append(Component.literal("A").withColor(0xFFD6E3));
        }else label.append(Component.literal(text));
        g.centeredText(font,label.withStyle(style->style.withBold(true)),0,0,PETAL);
        pose.popMatrix();
    }

    public enum Branch { GENERAL, NUCLEUS, DUNGEONS, CHAT, KUUDRA }
    public static void backdrop(GuiGraphicsExtractor g,int w,int h,Branch branch){
        var cfg=com.nucleus.NucleusMod.CONFIG;
        if(!cfg.menuBackground){
            g.fill(0,0,w,h,KcaMenu.CLASSIC_BODY);return;
        }
        int accent=switch(branch){
            case GENERAL -> ROSE;
            case CHAT -> PartyScreen.MINT;
            case KUUDRA -> KuudraScreen.ACCENT;
            case NUCLEUS -> cfg.nucleusAccent;
            case DUNGEONS -> cfg.dungeonAccent;
        };
        int base=switch(branch){
            case GENERAL -> 0xFF08070C;
            case CHAT -> 0xFF122825;
            case KUUDRA -> 0xFF421425;
            case NUCLEUS -> 0xFF2C2115;
            case DUNGEONS -> DUNGEON_INK;
        };
        com.nucleus.client.NucleusUi.backdrop(g,w,h,net.minecraft.client.Minecraft.getInstance().level!=null,base,accent);
    }
    public static com.nucleus.client.NucleusUi.NButton tab(String label,int x,int y,int width,boolean selected,int color,Runnable action){
        return KcaMenu.sectionTab(label,x,y,width,18,color,selected,action);
    }
    public static int tint(int base,int accent,int percent){
        int a=100-percent;
        return 0xFF000000 | (((((base>>16)&255)*a+((accent>>16)&255)*percent)/100)<<16)
            | (((((base>>8)&255)*a+((accent>>8)&255)*percent)/100)<<8) | (((base&255)*a+(accent&255)*percent)/100);
    }
    public static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h) {
        TimerSettingsScreen.card(g,x,y,w,h,EDGE,INK);
    }
    static void controlSurface(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean hot,boolean enabled,int accent){
        rounded(g,x+1,y+2,w,h,3,0x89100812);
        rounded(g,x,y,w,h,2,!enabled?0xff473b49:hot?accent:0xff795e72);
        rounded(g,x+1,y+1,w-2,h-2,1,enabled && hot?0xff51394a:0xff2d2430);
    }
    public static void button(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean highlight,boolean enabled) {
        button(g,x,y,w,h,highlight,enabled,ROSE);
    }
    public static void button(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean highlight,boolean enabled,int accent){
        button(g,x,y,w,h,highlight,enabled,accent,INK);
    }
    static void button(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean highlight,boolean enabled,int accent,int ink){
        if(!BrowseDetail.drawing() && !com.nucleus.NucleusMod.CONFIG.sidebarHome){
            TimerSettingsScreen.card(g,x,y,w,h,enabled?(highlight?tint(accent,PETAL,25):tint(ink,accent,45)):EDGE,highlight?tint(ink,accent,17):tint(ink,accent,3));
            return;
        }
        if(BrowseDetail.drawing()){
            controlSurface(g,x,y+1,w,h-2,highlight,enabled,accent);
            return;
        }
        // Leave a breathing space between adjacent navigation rows even when their hit boxes touch.
        int top=y+(h>=16?1:0);
        int height=h-2*(top-y);
        int surface=enabled?tint(ink,accent,highlight?25:11):tint(ink,MUTED,6);
        if(!BrowseDetail.drawing() || enabled && highlight){
            rounded(g,x,top,w,height,2,tint(ink,accent,enabled && highlight?69:35));
            rounded(g,x+1,top+1,w-2,height-2,1,surface);
        }else{
            rounded(g,x,top,w,height,2,surface);
        }
    }
}
