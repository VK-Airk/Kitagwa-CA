import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/** Measure the visible bounds without changing the sprites or decoding them during gameplay. */
class IndexIcons {
    private static final Map<String,String> offsets = new TreeMap<>();
    private static int measured;
    static void measure(String id, BufferedImage image) {
        int w=image.getWidth(),h=image.getHeight(),x0=w,y0=h,x1=0,y1=0;
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            if((image.getRGB(x,y)>>>24)<32)continue;
            x0=Math.min(x0,x); y0=Math.min(y0,y);
            x1=Math.max(x1,x+1); y1=Math.max(y1,y+1);
        }
        if(x1<=x0 || y1<=y0)throw new IllegalArgumentException("Empty icon "+id);
        int dx=w-x0-x1,dy=h-y0-y1;
        if(dx!=0 || dy!=0) offsets.put(id,dx/(float)w+" "+dy/(float)h);
        measured++;
    }
    public static void main(String[] args)throws Exception{
        Path main=Path.of(args[0]);
        for(String folder:List.of("nav","map")){
            try(var files=Files.list(main.resolve("resources/assets/kca/textures/"+folder))){
                for(Path p:files.filter(p->p.toString().endsWith(".png")).toList()){
                    var img=ImageIO.read(p.toFile());
                    if(img.getWidth()==img.getHeight() && img.getWidth()<=64)
                        measure("kca:textures/"+folder+"/"+p.getFileName(),img);
                }
            }
        }
        try(var jar=new ZipFile(args[1])){
            var paths=new TreeSet<String>();
            paths.add("map/decorations/player");
            var matches=Pattern.compile("\"(item/[a-z0-9_]+)\"").matcher(
                Files.readString(main.resolve("java/dev/purplepad/KcaMenu.java")));
            while(matches.find())paths.add(matches.group(1));
            for(String path:paths){
                String name="textures/"+path+".png";
                try(var stream=jar.getInputStream(jar.getEntry("assets/minecraft/"+name))){
                    measure("minecraft:"+name,ImageIO.read(stream));
                }
            }
        }
        Files.write(Path.of(args[2]),offsets.entrySet().stream().map(e->e.getKey()+" "+e.getValue()).toList());
        System.out.println("Measured "+measured+" sprites, centered "+offsets.size()+" asymmetric textures.");
    }
}
