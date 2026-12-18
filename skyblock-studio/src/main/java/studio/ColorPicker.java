package studio;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.network.chat.TextColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ColorPicker extends Screen {
    private final boolean accent;
    private final Screen parent;
    private final String reset;
    private final Consumer<String> apply;
    private String value;
    private String input;
    private int x,y;
    private EditBox box;
    private Button save;
    static String hex(String color){
        if(color==null || color.isBlank())return "";
        if(color.matches("#?[0-9A-Fa-f]{6}"))return "#"+color.replace("#","").toUpperCase(Locale.ROOT);
        return TextColor.parseColor(color).result().map(c->String.format(Locale.ROOT,"#%06X",c.getValue())).orElse("");
    }
    static void open(Screen parent,String title,String initial,String reset,Consumer<String> apply){
        open(parent,title,initial,reset,apply,false);
    }
    static void open(Screen parent,String title,String initial,String reset,Consumer<String> apply,boolean accent){
        Minecraft.getInstance().gui.setScreen(new ColorPicker(parent,title,initial,reset,apply,accent));
    }
    private ColorPicker(Screen parent,String title,String initial,String reset,Consumer<String> apply,boolean accent){
        super(Component.literal(title));this.accent=accent;
        this.parent=parent;this.reset=reset;this.apply=apply;
        this.value=initial;input=hex(initial);
    }
    private Button button(String label,int x,int y,int w,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x,y,w,19).build());
    }
    @Override protected void init(){
        x=(width-280)/2;y=(height-208)/2;
        var ranks=RankScreen.Rank.values();
        for(int i=0;i<ranks.length;i++){
            var rank=ranks[i];
            String color=accent && !rank.accent.isEmpty()?rank.accentColor:rank.color;
            var preset=button(rank.label(),x+i%3*94,y+24+i/3*23,90,()->{
                box.setValue(hex(color));value=color;
            });
            preset.setMessage(rank.coloredPrefix());
            preset.setTooltip(Tooltip.create(Component.literal("Use "+color+"  "+hex(color))));
        }
        box=addRenderableWidget(new EditBox(font,x,y+91,123,19,Component.literal("Hex color")));
        box.setMaxLength(12);box.setValue(input);box.setHint(Component.literal("#RRGGBB"));
        box.setResponder(s->{input=s;value=s.strip().matches("#?[a-fA-F0-9]{6}")?hex(s.strip()):"";save.active=!value.isEmpty();});
        button("Back",x,y+175,87,this::onClose);
        button(reset.isEmpty()?"Original":"Reset",x+91,y+175,92,()->{apply.accept(reset);onClose();});
        save=button("Apply",x+187,y+175,91,()->{apply.accept(value);onClose();});
        save.active=!hex(value).isEmpty();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){g.fill(0,0,width,height,0xfc151a24);}
    private int rgb(String color){return 0xff000000|Integer.parseInt(hex(color).substring(1),16);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        g.text(font,getTitle(),x,y+4,0xfff1cd85);
        String hint=accent?"Rank accents":"Rank colors";
        g.text(font,hint,x+278-font.width(hint),y+4,0xffc3c9d4);
        String chosen=hex(value);
        g.text(font,"Hex color",x,y+77,0xffc3c9d4);
        if(!chosen.isEmpty()){
            g.fill(x+133,y+91,x+278,y+110,rgb(value));
            g.fill(x,y+122,x+278,y+145,0xff070910);
            g.centeredText(font,value.replace('_',' ')+"   "+chosen,x+139,y+129,rgb(value));
        }else g.text(font,"Pick a rank color or enter six hex digits.",x,y+128,0xffefce93);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
