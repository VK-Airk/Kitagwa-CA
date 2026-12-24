package dev.purplepad;

import java.io.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Offsets are fractions of the target radius, so scaling and rotation share one pivot. */
public final class CenteredIcon {
    private record Shift(float x,float y) {}
    private static final Map<Identifier,Shift> SHIFTS=new HashMap<>();
    static {
        var input=CenteredIcon.class.getResourceAsStream("/kca-icons.txt");
        if(input!=null)try(var reader=new BufferedReader(new InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8))){
            for(String line;(line=reader.readLine())!=null;){
                var p=line.split(" ");
                SHIFTS.put(Identifier.parse(p[0]),new Shift(Float.parseFloat(p[1]),Float.parseFloat(p[2])));
            }
        }catch(IOException e){com.nucleus.NucleusMod.LOGGER.warn("Could not load icon alignment",e);}
    }
    private CenteredIcon(){}
    public static void draw(GuiGraphicsExtractor g,Identifier id,int x,int y,int radius){
        var shift=SHIFTS.get(id);
        if(shift!=null){
            g.pose().pushMatrix();
            g.pose().translate(shift.x*radius,shift.y*radius);
        }
        g.blit(id,x-radius,y-radius,x+radius,y+radius,0,1,0,1);
        if(shift!=null)g.pose().popMatrix();
    }
}
