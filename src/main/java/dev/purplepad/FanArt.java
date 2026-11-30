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
    private static final java.util.Map<FanArt,FanArt> branchImages=new java.util.HashMap<>();
    private static final java.util.Map<FanArt,java.nio.file.attribute.FileTime> branchTimes=new java.util.HashMap<>();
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
    static FanArt branch(boolean kuudra){
        var art=kuudra?KUUDRA:CHAT;
        try{
            seed();
            String name=kuudra?"kuudra.png":"party_chat.png";
            var path=folder.resolve(name);
            if(!java.nio.file.Files.isRegularFile(path))return EMPTY;
            var time=java.nio.file.Files.getLastModifiedTime(path);
            if(!time.equals(branchTimes.get(art))){
                var image=read(path,Identifier.fromNamespaceAndPath("kca","gallery/"+name),art.credit);
                branchImages.put(art,image);branchTimes.put(art,time);
            }
            return branchImages.get(art);
        }catch(java.io.IOException invalid){return EMPTY;}
    }
    static FanArt next(){
        try{
            seed();
            List<java.nio.file.Path> files;
            try(var stream=java.nio.file.Files.list(folder)){
                files=new ArrayList<>(stream.filter(java.nio.file.Files::isRegularFile)
                    .filter(f->f.getFileName().toString().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpg|jpeg)")).toList());
            }
            files.removeIf(f->f.getFileName().toString().equals("kuudra.png") || f.getFileName().toString().equals("party_chat.png"));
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
                        return new FanArt(id,w,h,label);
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
