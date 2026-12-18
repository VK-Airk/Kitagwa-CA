package studio;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueInput;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;
import java.util.function.Consumer;

final class StudioScreen extends Screen {
    private Looks.Look selected = Looks.initial();
    private List<Looks.Look> filtered = Looks.ALL;
    private final List<Button> rows = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final Map<Looks.Look,ItemStack> icons = new IdentityHashMap<>();
    private record Label(String text, int x, int y) {}
    private List<Looks.Look> source=Looks.ALL;
    private String sourceTitle="Active packs";
    private boolean scrolling;
    private int grab;
    private final Screen parent;
    private final Consumer<ItemStack> equip;
    private String query="", name="", base="", model="", dye="", scale="1", yaw="0", position="~ ~1 ~";
    private String status="", error="";
    private int glint, offset, catalogWidth, inspector, previewLeft, previewRight;
    private boolean displayTab, orbiting;
    private float orbit=24, pitch=-12;
    private Button prev, next;
    private Prop prop;
    private ItemStack stack = ItemStack.EMPTY;
    private Display.ItemDisplay display;
    private long lastSend;

    StudioScreen(StudioHome parent) {this(parent,null);}
    StudioScreen(Screen parent,Consumer<ItemStack> equip) {super(Component.literal("Items & displays"));this.parent=parent;this.equip=equip;}

    private Button button(String label, int x, int y, int w, int h, Runnable onClick) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> onClick.run()).bounds(x,y,w,h).build());
    }
    private EditBox field(String title, String value, String hint, int x, int y, int w, int max, Consumer<String> setter) {
        labels.add(new Label(title,x,y));
        EditBox box = addRenderableWidget(new EditBox(font,x,y+10,w,15,Component.literal(title)));
        box.setMaxLength(max);
        box.setValue(value);
        box.setHint(Component.literal(hint));
        box.setResponder(s -> {setter.accept(s); refresh();});
        return box;
    }

    @Override protected void init() {
        rows.clear(); labels.clear(); scrolling=false;
        catalogWidth = Math.min(205,Math.max(92,width/3));
        int iw = Math.min(254,Math.max(112,width/3));
        inspector = width-iw-7;
        previewLeft=catalogWidth+8; previewRight=inspector-5;
        String looks="Looks: "+sourceTitle;
        button(font.width(looks)>catalogWidth-15?sourceTitle:looks,7,4,catalogWidth-7,16,
            ()->minecraft.gui.setScreen(new LooksScreen(this)))
            .setTooltip(Tooltip.create(Component.literal("Choose Active packs, Hypixel Base or Looshy Block. See filming recommendations.")));
        button(equip==null?"< Home":"< Back",previewLeft,4,previewRight-previewLeft,16,this::onClose);
        EditBox search=addRenderableWidget(new EditBox(font,7,24,catalogWidth-7,16,Component.literal("Search looks")));
        search.setMaxLength(100);
        search.setValue(query); search.setHint(Component.literal("Search name or ID"));
        search.setResponder(s -> {
            query=s; offset=0;
            String needle=s.strip().toLowerCase(Locale.ROOT);
            filtered=source.stream().filter(look -> look.search().contains(needle)).toList();
            updateRows();
        });
        int count=Math.max(1,(height-100)/18);
        for(int i=0;i<count;i++){
            final int row=i;
            rows.add(button("",24,43+18*i,catalogWidth-33,17,() -> select(filtered.get(offset+row))));
        }
        int py=height-54;
        prev=button("<",7,py,24,16,() -> page(-rows.size()));
        next=button(">",catalogWidth-24,py,24,16,() -> page(rows.size()));
        updateRows();
        int hw=(iw-2)/2;
        button("Dye colors",inspector,4,hw,16,()->
            minecraft.gui.setScreen(new DyePicker(this,dye,s->dye=s)));
        button("Held base",inspector+hw+2,4,iw-hw-2,16,()->{
            var held=minecraft.player.getMainHandItem();
            if(held.isEmpty()){status="Hold an item to use its base.";return;}
            base=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
            rebuildWidgets();
        }).setTooltip(Tooltip.create(Component.literal("Use the material in your main hand for a new prop.")));
        if(source==Looks.ALL && selected.id().startsWith("DYE_")){
            String prefix="skyblockstudio:dye/"+selected.id().toLowerCase(Locale.ROOT);
            boolean baked=model.equals(prefix+"_baked"), flat=model.equals(prefix+"_flat");
            String[] modes={"Pack / profile","Baked head","Flat icon"};
            int mode=baked?1:flat?2:0;
            button(modes[mode]+" v",previewLeft,height-54,previewRight-previewLeft,16,()->
                DropMenu.open(this,previewLeft,height-54,previewRight-previewLeft,modes,mode,n->model=n==1?prefix+"_baked":n==2?prefix+"_flat":"")).setTooltip(Tooltip.create(Component.literal("Choose the active pack look, baked head and flat dye icon.")));
        }
        button("Item",inspector,24,hw,17,() -> tab(false)).active=displayTab;
        button("Display",inspector+hw+2,24,iw-hw-2,17,() -> tab(true)).active=!displayTab;
        int gap=Math.min(33,Math.max(26,(height-84)/4));
        if(!displayTab){
            field("Display name",name,selected.name(),inspector,44,iw,64,s->name=s);
            field("Base item",base,selected.material(),inspector,44+gap,iw,128,s->base=s);
            field("Model override",model,"From selected look",inspector,44+2*gap,iw,200,s->model=s);
            int split=Math.max(46,iw/2);
            field("Tint (hex)",dye,"#RRGGBB",inspector,44+3*gap,split-2,7,s->dye=s);
            labels.add(new Label("Glint",inspector+split,44+3*gap));
            String[] glints={"Default","On","Off"};
            button(glints[glint]+" v",inspector+split,54+3*gap,iw-split,15,()->
                DropMenu.open(this,inspector+split,54+3*gap,iw-split,glints,glint,n->glint=n));
        } else {
            field("Position",position,"~ ~1 ~",inspector,44,iw,65,s->position=s);
            field("Scale",scale,"1",inspector,44+gap,iw,12,s->scale=s);
            field("Yaw (degrees)",yaw,"0",inspector,44+2*gap,iw,12,s->yaw=s);
            if(equip==null){
                button("Arrange on surface",inspector,52+3*gap,iw,17,this::arrange)
                    .setTooltip(Tooltip.create(Component.literal("Aim at a surface before pressing K. Lay an item flat, stand it up, or adjust its angles.")));
            } else button("Reset view",inspector,52+3*gap,iw,17,()->{orbit=24;pitch=-12;});
        }
        String[] actions={"Give","Place","Copy give","Copy place"};
        int aw=(width-12)/4;
        if(equip!=null) button(parent instanceof ActorScreen?"Equip selected look":"Use selected look",6,height-22,width-12,18,()->{if(!stack.isEmpty()){equip.accept(stack.copy());onClose();}});
        else for(int i=0;i<actions.length;i++){
            final int action=i;
            String label=font.width(actions[i])<=aw-10?actions[i]:(i==2?"Copy G":"Copy P");
            button(label,6+i*aw,height-22,aw-2,18,()->act(action))
                .setTooltip(Tooltip.create(Component.literal(actions[i])));
        }
        refresh();
    }
    private void arrange(){
        if(prop==null)return;
        try{
            var data=TagParser.parseCompoundFully(prop.displayData());
            minecraft.gui.setScreen(new DisplayEditor(this,null,data,Prop.position(position)));
        }catch(Exception ex){status=ex.getMessage();}
    }
    void chooseSource(String title,List<Looks.Look> looks){
        if(looks==source)return;
        sourceTitle=title;
        source=looks;
        String id=selected.id();
        selected=source.stream().filter(l->l.id().equals(id)).findFirst().orElse(source.getFirst());
        query="";offset=0;filtered=source;model="";icons.clear();
    }
    private int travel(){return track()-thumb();}
    private int track(){return rows.size()*18-1;}
    private int thumb(){return filtered.size()<=rows.size()?track():Math.clamp(track()*rows.size()/filtered.size(),9,track());}
    private int thumbTop(){return 43+(int)Math.round((double)offset*travel()/Math.max(1,filtered.size()-rows.size()));}
    private void scrollTo(double y){
        if(travel()>0)page((int)Math.round((y-43-grab)*(filtered.size()-rows.size())/travel())-offset);
    }
    private void tab(boolean nextTab) { displayTab=nextTab; rebuildWidgets(); }
    private void select(Looks.Look look) {
        selected=look; status=""; model="";
        rebuildWidgets();
    }
    private void page(int delta) {
        offset=Math.clamp(offset+delta,0,Math.max(0,filtered.size()-rows.size()));
        updateRows();
    }
    private void updateRows() {
        offset=Math.min(offset,Math.max(0,filtered.size()-rows.size()));
        for(int i=0;i<rows.size();i++){
            Button b=rows.get(i);
            b.visible=offset+i<filtered.size();
            if(b.visible){
                var look=filtered.get(offset+i);
                b.setMessage(Component.literal(font.plainSubstrByWidth(look.name(),catalogWidth-40)));
                b.setTooltip(Tooltip.create(Component.literal(look.name()+" • "+look.id())));
            }
        }
        if(prev!=null)prev.active=offset>0;
        if(next!=null)next.active=offset+rows.size()<filtered.size();
    }
    private void refresh() {
        prop=null;stack=ItemStack.EMPTY;display=null;error="";status="";
        if(minecraft.level==null)return;
        try{
            var draft=new Prop(selected,base,model,name,dye,glint,scale,yaw);
            stack=draft.stack(minecraft.level.registryAccess());
            // A detached display uses the same fixed item context as the world prop.
            var preview=new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY,minecraft.level);
            preview.setId(1); // Detached previews never enter the level's entity index.
            var tag=TagParser.parseCompoundFully(draft.displayData());
            preview.load(TagValueInput.create(ProblemReporter.DISCARDING,minecraft.level.registryAccess(),tag));
            preview.tick();
            display=preview;prop=draft;
        } catch(Exception e){ error=Objects.toString(e.getMessage(),"Invalid item data."); }
    }
    private ItemStack icon(Looks.Look look) {
        if(icons.size()>160)icons.clear();
        return icons.computeIfAbsent(look,key->{
            try{return new Prop(look,"","","","",0,"1","0").stack(minecraft.level.registryAccess());}
            catch(Exception ignored){return ItemStack.EMPTY;}
        });
    }
    private void act(int action) {
        if(prop==null || minecraft.player==null || minecraft.getConnection()==null)return;
        try{
            boolean place=action==1 || action==3;
            String pos=place?Prop.position(position):"";
            String command=place?prop.place(pos):prop.give();
            if(action>=2){
                minecraft.keyboardHandler.setClipboard("/"+command);
                status=place?"Copied display command.":"Copied give command.";return;
            }
            long now=System.nanoTime();
            if(now-lastSend<650_000_000L)return;
            var connection=minecraft.getConnection();
            boolean nativeAction=connection.getCommands().getRoot().getChild(place?"summon":"give")!=null;
            if(nativeAction && fitsChat(command)) {
                sendShortCommand(connection,command); status="Sent to server. Check chat for the result.";
            } else if(minecraft.player.isCreative()){
                if(place && !nativeAction && !pos.equals("~ ~1 ~")) {status="Guest placement uses ~ ~1 ~. Copy place for other coordinates.";return;}
                var inventory=minecraft.player.getInventory();
                int slot=inventory.getFreeSlot();
                if(slot<0){status="Free one inventory slot first.";return;}
                if(place && nativeAction){
                    placeFromInventory(pos,slot);
                    lastSend=now;
                    return;
                }
                var copy=stack.copy();
                if(place)CustomData.update(DataComponents.CUSTOM_DATA,copy,tag->{
                    tag.putBoolean("sbs_staging",true);
                    tag.putFloat("sbs_size",prop.scale);
                    tag.putFloat("sbs_yaw",prop.yaw);
                });
                sendCreativeStack(copy,slot);
                if(place) {
                    sendShortCommand(connection,"trigger sbs_place set "+(slot+1));
                    status="Placement requested. Requires Studio helper and editor tag.";
                } else status="Sent prop to an empty inventory slot.";
            } else if(nativeAction) status="Long prop: switch to Creative or use Copy in a command block.";
            else status="Give and Place require Creative editor access or command permission.";
            lastSend=now;
        } catch(Exception e){status=Objects.toString(e.getMessage(),"Could not perform action.");}
    }
    private static boolean fitsChat(String command){return command.length()<=256;}
    private static void sendShortCommand(ClientPacketListener connection,String command){
        if(!fitsChat(command))throw new IllegalArgumentException("Command exceeds the server chat limit.");
        connection.sendCommand(command);
    }
    private void sendCreativeStack(ItemStack item,int slot){
        minecraft.gameMode.handleCreativeModeItemAdd(item,slot<9?36+slot:slot);
        minecraft.player.getInventory().setItem(slot,item);
    }
    private void placeFromInventory(String pos,int slot) throws Exception {
        StudioTransport.stage(minecraft,"item_display",pos,TagParser.parseCompoundFully(prop.displayData()),slot,List.of());
        status="Display requested. Check server feedback.";
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
        g.fill(0,0,width,21,0xff242a35);
        g.fill(0,height-25,width,height,0xff202631);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        super.extractRenderState(g,mx,my,delta);
        g.fill(catalogWidth-7,43,catalogWidth,43+track(),0xff10131a);
        g.fill(catalogWidth-7,thumbTop(),catalogWidth,thumbTop()+thumb(),scrolling?0xfff1cd85:0xff929dac);
        for(var label:labels)g.text(font,label.text,label.x,label.y,0xffb7bfcd);
        for(int i=0;i<rows.size() && offset+i<filtered.size();i++){
            var look=filtered.get(offset+i);
            g.item(icon(look),7,43+i*18);
            if(look==selected)g.fill(4,45+i*18,6,57+i*18,0xffe7b667);
        }
        g.centeredText(font,filtered.isEmpty()?"0":(offset+1)+"/"+filtered.size(),(catalogWidth+6)/2,height-50,0xffbbc2cc);
        int pw=previewRight-previewLeft, top=43, bottom=height-57, mid=(previewRight+previewLeft)/2;
        g.fill(previewLeft,top,previewRight,bottom,0xff15181f);
        if(displayTab && display!=null){
            var rotation=new Quaternionf().rotateZ((float)Math.PI).rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(orbit));
            var state=minecraft.getEntityRenderDispatcher().extractEntity(display,1);
            float viewScale=Math.min(pw,bottom-top)*0.54f/Math.max(1f,prop.scale/1.65f);
            g.entity(state,Math.max(3,viewScale),new Vector3f(),rotation,null,previewLeft,top,previewRight,bottom);
        }else if(!stack.isEmpty()){
            float zoom=Math.max(1,Math.min(pw-10,bottom-top-10)/18f);
            var pose=g.pose();pose.pushMatrix();pose.translate(mid,(bottom+top)/2f);pose.scale(zoom,zoom);
            g.item(stack,-8,-8);pose.popMatrix();
        }
        g.centeredText(font,font.plainSubstrByWidth(selected.name(),pw-2),mid,27,0xfff1cd85);
        String caption=displayTab?"Drag to orbit":selected.appearance();
        if(source!=Looks.ALL || !selected.id().startsWith("DYE_"))g.centeredText(font,font.plainSubstrByWidth(caption,pw),mid,bottom+4,0xffb6bdc9);
        String message=!error.isEmpty()?error:status;
        g.text(font,font.plainSubstrByWidth(message,width-14),7,height-34,error.isEmpty()?0xffdecb9f:0xffff9c91);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(x<catalogWidth && y>=43 && y<height-54){page(dy>0?-1:1);return true;}
        return super.mouseScrolled(x,y,dx,dy);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl) {
        if(e.button()==0 && e.x()>=catalogWidth-8 && e.x()<=catalogWidth+1 && e.y()>=43 && e.y()<43+track() && travel()>0){
            int top=thumbTop();grab=e.y()>=top && e.y()<top+thumb()?(int)e.y()-top:thumb()/2;
            scrolling=true;scrollTo(e.y());return true;
        }
        orbiting=displayTab && e.button()==0 && e.x()>=previewLeft && e.x()<=previewRight && e.y()>=43 && e.y()<height-57;
        return orbiting||super.mouseClicked(e,dbl);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(scrolling){scrollTo(e.y());return true;}
        if(orbiting){orbit+=(float)dx*2;pitch=Math.clamp(pitch+(float)dy,-85f,85f);return true;}
        return super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){if(scrolling){scrolling=false;return true;}orbiting=false;return super.mouseReleased(e);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
