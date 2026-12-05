package dev.purplepad;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

final class FanArt {
    static final FanArt
    SCHOOL=new FanArt("marin_credits",1545,1545,"Art by Meowfeis"), KUUDRA=new FanArt("kuudra",1280,1280,"Art by LuziusL474"),
    HELMET=new FanArt("marin_helmet",2000,2925,"Art by Piniacotta (@piniacottaalt)"), PORTRAIT=new FanArt("marin_portrait",406,754,"Artist unconfirmed"),
    MARIN_SUNGLASSES=new FanArt("marin_sunglasses",1920,1383,"Art by Midnite Blue Draws"),
    MARIN_BENCH=new FanArt("marin_bench",375,533,"Art by Arden"),
    MARIN_SALUTE=new FanArt("marin_salute",1440,1800,"Art by Takko (@_takk00)"),
    MARIN_LINE_ART=new FanArt("marin_line_art",1440,1800,"Art by Takko (@_takk00)"),
    UNIFORM_PORTRAIT=new FanArt("uniform_portrait",387,516,"Art by @shirrori");

    static final java.nio.file.Path folder=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kca/fan-art");
    private static final FanArt[] defaults={SCHOOL,HELMET,PORTRAIT,MARIN_SUNGLASSES,MARIN_BENCH,MARIN_SALUTE,MARIN_LINE_ART,UNIFORM_PORTRAIT};
    private static final FanArt EMPTY=new FanArt("empty",1,1,"Gallery is empty");
    private static java.nio.file.Path last;
    private static final Identifier LOCAL=Identifier.fromNamespaceAndPath("kca","local_gallery");
    final boolean local;
    final Identifier texture;
    final int width,height;
    final String credit;
    FanArt(String file,int width,int height,String credit){
        this.credit=credit;local=false;
        texture=Identifier.fromNamespaceAndPath("kca","textures/"+file+".png");
        this.width=width;this.height=height;
    }
    private static final FanArt CHAT=new FanArt("party_chat",128,128,"Chat artwork");
    static final boolean INCLUDED=FanArt.class.getResource("/assets/kca/no_artwork.txt")==null;
    private FanArt(Identifier texture,int w,int h,String label){local=true;width=w;height=h;credit=label;this.texture=texture;}
    private static void seed() throws java.io.IOException {
        if(java.nio.file.Files.isDirectory(folder))return;
        java.nio.file.Files.createDirectories(folder);
        var bundled=new ArrayList<>(List.of(defaults));bundled.add(KUUDRA);bundled.add(CHAT);
        for(var art:bundled){
            String name=art.texture.getPath().substring("textures/".length());
            try(var in=FanArt.class.getResourceAsStream("/assets/kca/textures/"+name)){
                if(in!=null)java.nio.file.Files.copy(in,folder.resolve(name));
            }
        }
    }
    private static final String[] filenames={"nucleus.png","general.png","dungeons.png","party_chat.png","kuudra.png"};
    private static final java.util.Map<String,FanArt> icons=new java.util.HashMap<>();
    private static final java.util.Map<String,java.nio.file.attribute.FileTime> modified=new java.util.HashMap<>();
    Identifier diamond;
    static FanArt branch(boolean kuudra){return branch(kuudra?4:3);}
    static FanArt branch(int id){
        try{
            seed();
            var path=folder.resolve(filenames[id]);
            if(id==2 && !java.nio.file.Files.isRegularFile(path))path=folder.resolve("uniform_portrait.png");
            if(!java.nio.file.Files.isRegularFile(path))return EMPTY;
            var name=path.getFileName().toString();
            var time=java.nio.file.Files.getLastModifiedTime(path);
            if(!time.equals(modified.get(name))){
                String credit=id==4?KUUDRA.credit:id==3?CHAT.credit:name.equals("uniform_portrait.png")?UNIFORM_PORTRAIT.credit:name;
                var art=read(path,Identifier.fromNamespaceAndPath("kca","gallery/branch_"+id),credit);
                icons.put(name,art);modified.put(name,time);
            }
            return icons.get(name);
        }catch(java.io.IOException error){return EMPTY;}
    }
    static FanArt next(){
        try{
            seed();
            List<java.nio.file.Path> files;
            try(var stream=java.nio.file.Files.list(folder)){
                files=new ArrayList<>(stream.filter(java.nio.file.Files::isRegularFile)
                    .filter(f->f.getFileName().toString().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpg|jpeg)")).toList());
            }
            files.removeIf(f->java.util.Arrays.asList(filenames).contains(f.getFileName().toString()));
            Collections.shuffle(files);
            if(files.size()>1 && files.getFirst().equals(last))Collections.swap(files,0,1);
            for(var f:files){
                try{
                    String name=f.getFileName().toString(),label=name;
                    for(var art:defaults)if(art.texture.getPath().equals("textures/"+name))label=art.credit;
                    var image=read(f,LOCAL,label);last=f;return image;
                }catch(java.io.IOException invalid){com.nucleus.NucleusMod.LOGGER.warn("Unreadable gallery image {}",f.getFileName());}
            }
        }catch(java.io.IOException error){com.nucleus.NucleusMod.LOGGER.warn("Could not open gallery",error);}
        return EMPTY;
    }
    private static FanArt read(java.nio.file.Path f,Identifier id,String label)throws java.io.IOException{
                try(var input=javax.imageio.ImageIO.createImageInputStream(f.toFile())){
                    var readers=javax.imageio.ImageIO.getImageReaders(input);if(!readers.hasNext())throw new java.io.IOException("Unknown image format");
                    var reader=readers.next();
                    try{
                        reader.setInput(input,true,true);int w=reader.getWidth(0),h=reader.getHeight(0);
                        var param=reader.getDefaultReadParam();
                        int step=Math.max(1,(Math.max(w,h)+1023)/1024);param.setSourceSubsampling(step,step,0,0);
                        var pixels=reader.read(0,param);
                        register(id,pixels);
                        var art=new FanArt(id,w,h,label);
                        if(id.getPath().startsWith("gallery/branch_")){
                            var face=new java.awt.image.BufferedImage(192,192,java.awt.image.BufferedImage.TYPE_INT_ARGB);
                            var graphics=face.createGraphics();
                            try{
                                graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                                int size=Math.min(pixels.getWidth(),pixels.getHeight());
                                int x=(pixels.getWidth()-size)/2,y=(pixels.getHeight()-size)/4;
                                graphics.drawImage(pixels,0,0,192,192,x,y,x+size,y+size,null);
                            }finally{graphics.dispose();}
                            for(int y=0;y<192;y++)for(int x=0;x<192;x++){
                                int color=face.getRGB(x,y);
                                float coverage=Math.clamp(96.5f-Math.abs(x-95.5f)-Math.abs(y-95.5f),0,1);
                                face.setRGB(x,y,(Math.round((color>>>24)*coverage)<<24)|(color&0xffffff));
                            }
                            art.diamond=Identifier.fromNamespaceAndPath("kca","portraits/"+id.getPath().substring(8));
                            register(art.diamond,face);
                        }
                        return art;
                    }finally{reader.dispose();}
                }
    }
    private static void register(Identifier id,java.awt.image.BufferedImage pixels){
        var nativeImage=new com.mojang.blaze3d.platform.NativeImage(pixels.getWidth(),pixels.getHeight(),false);
        for(int y=0;y<pixels.getHeight();y++)for(int x=0;x<pixels.getWidth();x++)nativeImage.setPixel(x,y,pixels.getRGB(x,y));
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id,
            new net.minecraft.client.renderer.texture.DynamicTexture(()->"KCA gallery",nativeImage));
    }
    boolean visible(){return this!=EMPTY && (local || INCLUDED);}
    void draw(GuiGraphicsExtractor g,int x,int y,int availableWidth,int availableHeight){
        if(!visible())return;
        float scale=Math.min(availableWidth/(float)width,availableHeight/(float)height);
        float nativeScale=1f/Math.max(1,net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
        scale=Math.min(scale,nativeScale);
        int w=Math.round(scale*width),h=Math.round(scale*height);
        int left=x+(availableWidth-w)/2,top=y+(availableHeight-h)/2;
        g.blit(texture,left,top,left+w,top+h,0,1,0,1);
    }
}
