package dev.purplepad;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.nucleus.client.mixin.GuiSceneAccessor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The menu uses a filtered coverage atlas of Liberation Sans Regular.
 * Metrics are quarter GUI pixels at the nominal ten-unit type size. */
public final class MenuType {
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("kca","textures/gui/menu_type.png");
    private static final String EXTRA="…›‹↑↓’°·×–−";
    private static final int[] ADVANCE={11,11,14,22,22,36,27,8,13,13,16,23,11,13,11,11,22,22,22,22,22,22,22,22,22,22,11,11,23,23,23,22,41,27,27,29,29,27,24,31,29,11,20,27,22,33,29,31,27,31,29,27,24,29,27,38,27,27,24,11,11,11,19,22,13,22,22,20,22,22,11,22,22,9,9,20,9,33,22,22,22,22,13,20,11,22,20,29,20,20,20,13,10,13,23,40,13,13,20,20,9,16,13,23,22,23};
    private static final Identifier SYSTEM_ATLAS=Identifier.fromNamespaceAndPath("kca","menu/system_sans");
    private static final String SYSTEM_EXTRA="•—✓◆◇▲▼▶◀éèêëàáâäãçíîïñôöùúûüÉÀÇÖÜ";
    private static final int[] systemAdvance=new int[ADVANCE.length+SYSTEM_EXTRA.length()];
    static final String[] FACES={"Studio sans","Helvetica style","Book serif","KCA classic","Minecraft"};
    private static String uploadedFace;
    public static String face(){
        var cfg=com.nucleus.NucleusMod.CONFIG;
        return cfg.menuTypeface!=null?cfg.menuTypeface:cfg.helveticaMenuFont?FACES[1]:FACES[2];
    }
    static void chooseFace(int index){
        var cfg=com.nucleus.NucleusMod.CONFIG;
        cfg.menuTypeface=FACES[index];cfg.helveticaMenuFont=index==1;
    }
    private static String systemFamily;
    private static boolean uploaded;
    private MenuType(){}
    static String systemFamily(){
        if(systemFamily==null){
            var available=new java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            java.util.Collections.addAll(available,java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames(java.util.Locale.ROOT));
            systemFamily="SansSerif";
            for(String family:new String[]{"Helvetica Neue","Helvetica","Arial","Nimbus Sans","Liberation Sans"})
                if(available.contains(family)){systemFamily=family;break;}
        }
        return systemFamily;
    }
    private static boolean systemFont(){
        String face=face();if(face.equals(FACES[3]))return false;
        if(!uploaded || !face.equals(uploadedFace)){loadSystemFont();uploadedFace=face;}
        return true;
    }
    private static void loadSystemFont(){
        var bitmap=new java.awt.image.BufferedImage(1024,640,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var graphics=bitmap.createGraphics();
        try{
            String selected=face();
            graphics.setFont(new java.awt.Font(selected.equals(FACES[2])?"Georgia":selected.equals(FACES[0])?"Segoe UI":systemFamily(),java.awt.Font.PLAIN,40));
            graphics.setColor(java.awt.Color.WHITE);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS,java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            var metrics=graphics.getFontMetrics();
            for(int i=0;i<systemAdvance.length;i++){
                char c=i<95?(char)(32+i):i<ADVANCE.length?EXTRA.charAt(i-95):SYSTEM_EXTRA.charAt(i-ADVANCE.length);
                systemAdvance[i]=metrics.charWidth(c);
                graphics.drawString(String.valueOf(c),i%16*64+4,i/16*64+34);
            }
        }finally{graphics.dispose();}
        var pixels=new com.mojang.blaze3d.platform.NativeImage(1024,640,false);
        for(int y=0;y<640;y++)for(int x=0;x<1024;x++)pixels.setPixel(x,y,bitmap.getRGB(x,y)|0x00ffffff);
        var texture=new net.minecraft.client.renderer.texture.DynamicTexture(()->"KCA menu type",pixels){
            {sampler=com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);}
        };
        Minecraft.getInstance().getTextureManager().register(SYSTEM_ATLAS,texture);
        uploaded=true;
    }
    private static int glyph(char c){
        if(c>=32 && c<=126)return c-32;
        int i=EXTRA.indexOf(c);
        if(i>=0)return 95+i;
        int extra=SYSTEM_EXTRA.indexOf(c);
        return extra>=0 && systemFont()?ADVANCE.length+extra:-1;
    }
    public static float width(String value,float size){
        if(value.indexOf('§')>=0)value=net.minecraft.ChatFormatting.stripFormatting(value);
        if(face().equals("Minecraft"))return Minecraft.getInstance().font.width(value)*size/10f;
        int[] widths=systemFont()?systemAdvance:ADVANCE;
        int advance=0;
        for(int i=0;i<value.length();i++){
            int id=glyph(value.charAt(i));
            if(id<0)return Minecraft.getInstance().font.width(KcaTheme.label(value))*size/10;
            advance+=widths[id];
        }
        return advance*size/40;
    }
    public static void draw(GuiGraphicsExtractor g,String value,float x,float y,float size,int color){
        if(face().equals("Minecraft")){
            var pose=g.pose();pose.pushMatrix();pose.translate(x,y+1);pose.scale(size/10f,size/10f);
            g.text(Minecraft.getInstance().font,value,0,0,color,false);pose.popMatrix();return;
        }
        if(value.indexOf('§')>=0){
            int ink=color,start=0;float pen=x;
            for(int i=0;i+1<value.length();i++){
                if(value.charAt(i)!='§')continue;
                if(i>start){String run=value.substring(start,i);draw(g,run,pen,y,size,ink);pen+=width(run,size);}
                var format=net.minecraft.ChatFormatting.getByCode(value.charAt(++i));
                if(format==net.minecraft.ChatFormatting.RESET)ink=color;
                else if(format!=null){
                    var tint=net.minecraft.network.chat.TextColor.fromLegacyFormat(format);
                    if(tint!=null)ink=(color&0xff000000)|tint.getValue();
                }
                start=i+1;
            }
            if(start>0){if(start<value.length())draw(g,value.substring(start),pen,y,size,ink);return;}
        }
        for(int i=0;i<value.length();i++){
            if(glyph(value.charAt(i))<0){
                var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(size/10,size/10);
                g.text(Minecraft.getInstance().font,KcaTheme.label(value),0,0,color,false);pose.popMatrix();return;
            }
        }
        var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(size/40,size/40);
        boolean system=systemFont();
        int[] widths=system?systemAdvance:ADVANCE;
        Identifier atlas=system?SYSTEM_ATLAS:ATLAS;
        int pen=0;
        for(int i=0;i<value.length();i++){
            int id=glyph(value.charAt(i));
            if(id!=0)g.blit(RenderPipelines.GUI_TEXTURED,atlas,pen-4,0,(id%16)*64f,(id/16)*64f,64,64,64,64,1024,system?640:448,color);
            pen+=widths[id];
        }
        pose.popMatrix();
    }
    /** Branch names survive across frames. Lay out their glyphs once per typeface. */
    static final class MapLabel {
        final String text;
        final float size;
        final int[] ids,offsets;
        String typeface;
        Identifier atlas;
        int atlasHeight,advance;
        float halfWidth;
        MapLabel(String text,float size){
            this.text=text;this.size=size;
            ids=new int[text.length()];offsets=new int[ids.length];measure();
        }
        void measure(){
            if(face().equals(typeface))return;
            typeface=face();atlas=null;advance=0;
            halfWidth=width(text,size)/2;
            if(typeface.equals("Minecraft"))return;
            boolean system=systemFont();
            int[] widths=system?systemAdvance:ADVANCE;
            for(int i=0;i<ids.length;i++){
                int id=glyph(text.charAt(i));
                if(id<0)return;
                ids[i]=id;offsets[i]=advance-4;advance+=widths[id];
            }
            atlas=system?SYSTEM_ATLAS:ATLAS;atlasHeight=system?640:448;
        }
        void draw(GuiGraphicsExtractor g,ScreenRectangle clip,int x,int y,int color){
            measure();
            if(atlas==null){MenuType.draw(g,text,x-halfWidth,y,size,color);return;}
            var pose=new Matrix3x2f(g.pose()).translate(x-halfWidth,y).scale(size/40);
            var bounds=new ScreenRectangle(-4,0,advance+64,64).transformMaxBounds(pose).intersection(clip);
            if(bounds==null)return;
            var texture=Minecraft.getInstance().getTextureManager().getTexture(atlas);
            var setup=TextureSetup.singleTexture(texture.getTextureView(),texture.getSampler());
            ((GuiSceneAccessor)g).kcaSceneState().addGuiElement(new GlyphRun(ids,offsets,atlasHeight,pose,color,setup,clip,bounds));
        }
    }
    private record GlyphRun(int[] ids,int[] offsets,int height,Matrix3x2f pose,int color,TextureSetup textureSetup,
                            ScreenRectangle scissorArea,ScreenRectangle bounds) implements GuiElementRenderState {
        public RenderPipeline pipeline(){return RenderPipelines.GUI_TEXTURED;}
        public void buildVertices(VertexConsumer out){
            for(int i=0;i<ids.length;i++){
                int id=ids[i];if(id==0)continue;
                float x=offsets[i],u=(id%16)/16f,v=(id/16)*64f/height,v1=v+64f/height;
                out.addVertexWith2DPose(pose,x,0).setUv(u,v).setColor(color);
                out.addVertexWith2DPose(pose,x,64).setUv(u,v1).setColor(color);
                out.addVertexWith2DPose(pose,x+64,64).setUv(u+.0625f,v1).setColor(color);
                out.addVertexWith2DPose(pose,x+64,0).setUv(u+.0625f,v).setColor(color);
            }
        }
    }
    /** Inventory text is drawn directly over the world. Match the menu face and retain contrast. */
    public static void inventory(GuiGraphicsExtractor g,String text,int x,int y,int color,boolean shadow){
        if(shadow)draw(g,text,x+1,y,10,0xaa100914);
        draw(g,text,x,y-1,10,color);
    }
    public static int inventoryWidth(String text){return (int)Math.ceil(width(text,10));}

    public static String fit(String value,float available,float size){
        if(width(value,size)<=available)return value;
        int end=value.length();
        float ellipsis=width("…",size);
        while(end>0 && width(value.substring(0,end),size)+ellipsis>available)end--;
        return value.substring(0,end).stripTrailing()+"…";
    }
    public static void center(GuiGraphicsExtractor g,String value,int cx,int top,float size,int color){
        draw(g,value,cx-width(value,size)/2,top,size,color);
    }
}
