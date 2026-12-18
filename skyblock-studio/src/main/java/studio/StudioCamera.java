package studio;
import net.minecraft.client.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import org.lwjgl.glfw.GLFW;

public final class StudioCamera extends Screen {
    private static boolean enabled,wasHidden;
    private static KeyMapping photo,clear;
    private static int captureDelay;
    private static final String[] LABELS={"Open Studio","Screenshot mode","Take screenshot","Clear my chat"};
    private KeyMapping[] bindings;
    private KeyMapping listening;
    private int x,y,w;
    private final Screen parent;
    private String status="";
    StudioCamera(Screen parent){super(Component.literal("Camera"));this.parent=parent;}
    static void register(KeyMapping.Category category){
        photo=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblockstudio.photo",GLFW.GLFW_KEY_F6,category));
        clear=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblockstudio.clear",GLFW.GLFW_KEY_UNKNOWN,category));
    }
    public static boolean active(){return enabled;}
    private static void toggle(Minecraft mc){
        var hud=mc.gui.hud;
        if(!enabled)wasHidden=hud.isHidden();
        enabled=!enabled;
        if(hud.isHidden()!=(enabled || wasHidden))hud.toggle();
    }
    private static void clearChat(Minecraft mc){
        mc.gui.hud.getChat().clearMessages(false);
        mc.gui.hud.getChat().resetChatScroll();
    }
    static void tick(Minecraft mc){
        if(enabled && !mc.gui.hud.isHidden())enabled=false;
        if(enabled && (mc.level==null || mc.player==null))toggle(mc);
        boolean ready=mc.player!=null && mc.level!=null && mc.gui.screen()==null && mc.gui.overlay()==null;
        if(!ready)captureDelay=0;
        else if(captureDelay>0 && --captureDelay==0)Screenshot.grab(mc,false);
        while(photo.consumeClick())if(ready)toggle(mc);
        while(clear.consumeClick())if(ready)clearChat(mc);
    }
    private Button button(String text,int left,int top,int width,Runnable run){
        return addRenderableWidget(Button.builder(Component.literal(text),b->run.run()).bounds(left,top,width,18).build());
    }
    private String conflict(KeyMapping binding){
        if(!binding.isUnbound())for(var other:minecraft.options.keyMappings){
            // Debug shortcuts such as F3 + F6 don't consume the key on its own.
            if(other.getCategory()==KeyMapping.Category.DEBUG && other!=minecraft.options.keyDebugModifier)continue;
            if(other!=binding && other.same(binding))return Component.translatable(other.getName()).getString();
        }
        return "";
    }
    private void assign(KeyMapping binding,InputConstants.Key key){
        listening=null;
        binding.setDown(false);
        binding.setKey(key);
        KeyMapping.resetMapping();
        minecraft.options.save();
        String other=conflict(binding);
        status=other.isEmpty()?"Saved":"Also bound to "+other;
        rebuildWidgets();
    }
    @Override public boolean keyPressed(KeyEvent e){
        if(listening==null)return super.keyPressed(e);
        if(e.key()==GLFW.GLFW_KEY_ESCAPE){listening=null;status="";rebuildWidgets();}
        else if(e.key()==GLFW.GLFW_KEY_BACKSPACE)assign(listening,InputConstants.UNKNOWN);
        else assign(listening,InputConstants.getKey(e));
        return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        if(listening==null)return super.mouseClicked(e,dbl);
        assign(listening,InputConstants.Type.MOUSE.getOrCreate(e.button()));return true;
    }
    @Override protected void init(){
        w=Math.min(330,width-16);x=(width-w)/2;y=(height-220)/2;
        bindings=new KeyMapping[]{StudioClient.openKey,photo,minecraft.options.keyScreenshot,clear};
        button(enabled?"Exit screenshot mode":"Hide HUD and keep nametags",x,y+16,w,()->{
            toggle(minecraft);minecraft.gui.setScreen(null);
        });
        int half=(w-4)/2;
        button("Take screenshot",x,y+37,half,()->{minecraft.gui.setScreen(null);captureDelay=4;});
        button("Clear my chat",x+half+4,y+37,half,()->{
            clearChat(minecraft);status="Chat cleared. Command history kept.";
        });
        for(int i=0;i<bindings.length;i++){
            var key=bindings[i];
            int top=y+78+i*21;
            String conflict=conflict(key);
            String label=key==listening?"Press a key":key.isUnbound()?"Unbound":key.getTranslatedKeyMessage().getString();
            var keyButton=button(label,x+115,top,w-172,()->{listening=key;status="";rebuildWidgets();});
            if(!conflict.isEmpty()){
                keyButton.setTooltip(Tooltip.create(Component.literal("Also bound to "+conflict)));
                keyButton.setMessage(Component.literal(label).withStyle(net.minecraft.ChatFormatting.RED));
            }
            button("Reset",x+w-53,top,53,()->assign(key,key.getDefaultKey())).active=!key.isDefault();
        }
        button("All key binds",x,y+197,half,()->minecraft.gui.setScreen(new KeyBindsScreen(this,minecraft.options)));
        button("Back",x+half+4,y+197,half,this::onClose);
    }
    @Override public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float dt){
        super.extractRenderState(g,x,y,dt);
        g.text(font,"Camera",this.x,this.y+2,0xfff1cd85);
        g.text(font,"Controls",this.x,this.y+63,0xfff1cd85);
        for(int i=0;i<LABELS.length;i++)g.text(font,LABELS[i],this.x,this.y+83+21*i,0xffe6ebf1);
        String hint=listening==null?(status.isEmpty()?"Click a key to change it. Red means a conflict.":status)
            :"Press a key or mouse button. Esc cancels.";
        g.text(font,font.plainSubstrByWidth(hint,w),this.x,this.y+165,0xffccd4df);
        g.text(font,listening==null?"Screenshot uses Minecraft's key binding.":"Backspace clears the binding.",this.x,this.y+178,0xffacb7c5);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
