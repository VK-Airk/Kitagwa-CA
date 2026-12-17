import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Run java tools/RagGaugeAtlas.java from the project root to rebuild the HUD layers. */
class RagGaugeAtlas {
    private static final Path NAV=Path.of("src/main/resources/assets/kca/textures/nav");
    private static final BufferedImage sheet=new BufferedImage(128,48,BufferedImage.TYPE_INT_ARGB);
    private static final int INK=0xff140f1b;
    // Extend the reference by two steps, taper the tip and flare the guard.
    // Neutral values let the HUD shade the entire silhouette from a single color.
    private static void hollow(){
        String[] cells={
            "............cc",
            "..........ccii",
            ".........cciii",
            "........cciii.",
            ".......cciii..",
            ".n....cciii...",
            ".nn..cciii....",
            ".nnncciii.....",
            "..nnniii......",
            "...ngbi.......",
            "..nbbbb.......",
            ".nbb.bbb......",
            "nbb...bbb.....",
            "bb............"
        };
        for(int y=0;y<28;y++)for(int x=0;x<28;x++){
            char cell=cells[y/2].charAt(x/2);
            int shade=switch(cell){
                case 'n' -> 99;
                case 'b' -> 147;
                case 'g' -> 198;
                case 'c' -> 73;
                case 'i' -> 109;
                default -> 0;
            };
            if(shade!=0)sheet.setRGB(76+x,14+y,0xff000000|shade*0x010101);
            if(cell=='c')sheet.setRGB(x,y,0xffffffff);
            if(cell=='i')sheet.setRGB(28+x,y,0xffffffff);
        }
    }
    private static void oct(int x,int y,int w,int h,int corner,int color){
        for(int row=0;row<h;row++){
            int inset=Math.max(0,corner-Math.min(row,h-1-row));
            for(int i=inset;i<w-inset;i++)sheet.setRGB(x+i,24+y+row,color);
        }
    }
    private static void bar(){
        // The badge ends at x20. Leave two pixels clear before the frame starts.
        oct(0,0,21,21,10,INK);
        oct(1,1,19,19,9,0xff86502a);
        for(int y=1;y<=10;y++)oct(11-y,y,2*y-1,1,0,0xffcf852b);
        oct(2,2,17,17,8,0xff2c1c2a);
        oct(23,5,51,11,2,INK);
        oct(24,6,49,9,2,0xff67515e);
        oct(26,6,45,1,0,0xff917481);
        oct(25,7,47,7,1,0xff201827);
        oct(26,8,45,1,0,0xff392839);
        for(int i=0;i<45;i++){
            boolean tick=i%9==8 && i<44;
            if(tick)sheet.setRGB(26+i,31,0xffb99b82);
            for(int y=0;y<5;y++){
                sheet.setRGB(76+i,y,y==4?0xffcdabbb:0xffffffff);
                sheet.setRGB(76+i,6+y,tick?0x88201326:0);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        hollow();
        bar();
        ImageIO.write(sheet,"png",NAV.resolve("rag_gauges.png").toFile());
    }
}
