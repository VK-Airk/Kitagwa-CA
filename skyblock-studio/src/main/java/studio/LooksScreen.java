package studio;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class LooksScreen extends Screen {
    private final StudioScreen parent;
    private String status="";
    private int left,top,panel;

    LooksScreen(StudioScreen parent){
        super(Component.literal("Item models"));
        this.parent=parent;
    }

    private void source(String title,String namespace,int y){
        addRenderableWidget(Button.builder(Component.literal(title),b->{
            var looks=namespace==null?Looks.ALL:PackLooks.load(minecraft.getResourceManager(),namespace,title);
            if(looks.isEmpty()){
                status="Put "+(StudioPacks.HYPIXEL.equals(namespace)?"Hypixel-SkyBlock-88.zip":"the Looshy Block ZIP")+" in resourcepacks, then press F3 + T.";
                return;
            }
            parent.chooseSource(title,looks);
            onClose();
        }).bounds(left,y,panel,18).build());
    }
    @Override protected void init(){
        panel=Math.min(365,width-20);
        left=(width-panel)/2;
        top=Math.max(5,(height-216)/2);
        source("Active packs",null,top+16);
        source("Hypixel Base",StudioPacks.HYPIXEL,top+38);
        source("Looshy Block",StudioPacks.LOOSHY,top+60);
        addRenderableWidget(Button.builder(Component.literal("Back"),b->onClose()).bounds(left,top+192,panel,18).build());
    }

    private void tip(GuiGraphicsExtractor g,String id,String text,int row){
        boolean installed=FabricLoader.getInstance().isModLoaded(id);
        g.text(font,text,left,top+116+row*14,0xffd1d8e1);
        String label=installed?"Installed":"Optional";
        g.text(font,label,left+panel-font.width(label),top+116+row*14,installed?0xff9addad:0xffb6bdc9);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        g.text(font,"Item models",left,top,0xfff1cd85);
        g.text(font,"Each camera needs the same Studio JAR and pack ZIP.",left,top+83,0xffc2cedd);
        g.text(font,"Recommended for filming",left,top+101,0xfff1cd85);
        tip(g,"axiom","Axiom  /  Move and rotate displays",0);
        tip(g,"flashback","Flashback  /  Record and edit camera paths",1);
        tip(g,"litematica","Litematica  /  Place filming sets",2);
        int y=top+163;
        for(var line:font.split(Component.literal(status),panel)){
            g.text(font,line,left,y,0xffefce93);
            y+=10;
        }
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
