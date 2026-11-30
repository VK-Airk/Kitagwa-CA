package dev.purplepad;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The menu uses a filtered coverage atlas of Liberation Sans Regular.
 * Metrics are quarter GUI pixels at the nominal ten-unit type size. */
final class MenuType {
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("kca","textures/gui/menu_type.png");
    private static final String EXTRA="…›‹↑↓’";
    private static final int[] ADVANCE={11,11,14,22,22,36,27,8,13,13,16,23,11,13,11,11,22,22,22,22,22,22,22,22,22,22,11,11,23,23,23,22,41,27,27,29,29,27,24,31,29,11,20,27,22,33,29,31,27,31,29,27,24,29,27,38,27,27,24,11,11,11,19,22,13,22,22,20,22,22,11,22,22,9,9,20,9,33,22,22,22,22,13,20,11,22,20,29,20,20,20,13,10,13,23,40,13,13,20,20,9};
    private static final Identifier SYSTEM_ATLAS=Identifier.fromNamespaceAndPath("kca","menu/system_sans");
    private static final int[] systemAdvance=new int[ADVANCE.length];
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
        if(!com.nucleus.NucleusMod.CONFIG.helveticaMenuFont)return false;
        if(!uploaded)loadSystemFont();
        return true;
    }
    private static void loadSystemFont(){
        var bitmap=new java.awt.image.BufferedImage(1024,448,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var graphics=bitmap.createGraphics();
        try{
            graphics.setFont(new java.awt.Font(systemFamily(),java.awt.Font.PLAIN,40));
            graphics.setColor(java.awt.Color.WHITE);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS,java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            var metrics=graphics.getFontMetrics();
            for(int i=0;i<systemAdvance.length;i++){
                char c=i<95?(char)(32+i):EXTRA.charAt(i-95);
                systemAdvance[i]=metrics.charWidth(c);
                graphics.drawString(String.valueOf(c),i%16*64+4,i/16*64+34);
            }
        }finally{graphics.dispose();}
        var pixels=new com.mojang.blaze3d.platform.NativeImage(1024,448,false);
        for(int y=0;y<448;y++)for(int x=0;x<1024;x++)pixels.setPixel(x,y,bitmap.getRGB(x,y)|0x00ffffff);
        var texture=new net.minecraft.client.renderer.texture.DynamicTexture(()->"KCA menu type",pixels){
            {sampler=com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);}
        };
        Minecraft.getInstance().getTextureManager().register(SYSTEM_ATLAS,texture);
        uploaded=true;
    }
    private static int glyph(char c){
        if(c>=32 && c<=126)return c-32;
        int i=EXTRA.indexOf(c);
        return i<0?-1:95+i;
    }
    static float width(String value,float size){
        int[] widths=systemFont()?systemAdvance:ADVANCE;
        int advance=0;
        for(int i=0;i<value.length();i++){
            int id=glyph(value.charAt(i));
            if(id<0)return Minecraft.getInstance().font.width(KcaTheme.label(value))*size/10;
            advance+=widths[id];
        }
        return advance*size/40;
    }
    static void draw(GuiGraphicsExtractor g,String value,float x,float y,float size,int color){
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
            if(id!=0)g.blit(RenderPipelines.GUI_TEXTURED,atlas,pen-4,0,(id%16)*64f,(id/16)*64f,64,64,64,64,1024,448,color);
            pen+=widths[id];
        }
        pose.popMatrix();
    }
    static String fit(String value,float available,float size){
        if(width(value,size)<=available)return value;
        int end=value.length();
        float ellipsis=width("…",size);
        while(end>0 && width(value.substring(0,end),size)+ellipsis>available)end--;
        return value.substring(0,end).stripTrailing()+"…";
    }
    static void center(GuiGraphicsExtractor g,String value,int cx,int top,float size,int color){
        draw(g,value,cx-width(value,size)/2,top,size,color);
    }
}
