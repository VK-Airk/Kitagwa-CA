package studio;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.*;
import org.joml.Quaternionf;

final class DisplayEditor extends Screen {
    private static final String[] BILLBOARDS={"fixed","center","vertical","horizontal"};
    private record Label(String text,int x,int y){}
    private final List<Label> labels=new ArrayList<>();
    private final Screen parent;
    private final SceneTarget target;
    private final CompoundTag original;
    private final String kind,initialPosition;
    private final String[] scale=new String[3];
    private final String initialText;
    private String position,yaw,pitch,roll="0",content,billboard,lineWidth;
    private boolean appearance,clearRotation,shadow,transparent,dragging,settingPosition;
    private String color="";
    private int side;
    private float orbit=18,viewPitch=-30;
    private String error="",status="";
    private EditBox positionBox;
    private Vec3 surface;
    private CompoundTag replacement;
    private Display preview;
    private DisplayGeometry geometry;
    private long lastSubmit;
    private boolean startOnSurface;

    DisplayEditor(Screen parent,SceneTarget target,CompoundTag data,String position){
        super(Component.literal(target==null?"Arrange prop":"Edit display"));
        this.parent=parent;
        this.target=target;
        original=data;
        this.position=initialPosition=position;
        kind=target==null?"item_display":SceneScreen.kind(target.entity());
        var angles=data.getListOrEmpty("Rotation");
        yaw=Float.toString(angles.getFloatOr(0,0));
        pitch=Float.toString(angles.getFloatOr(1,0));
        var sizes=data.getCompoundOrEmpty("transformation").getListOrEmpty("scale");
        for(int i=0;i<3;i++)scale[i]=Float.toString(sizes.getFloatOr(i,1));
        billboard=data.getStringOr("billboard","fixed");
        initialText=content=data.read("text",ComponentSerialization.CODEC).map(Component::getString).orElse("").replace("\n","\\n");
        shadow=data.getBooleanOr("shadow",false);
        transparent=data.getIntOr("background",0x40000000)==0 && !data.getBooleanOr("default_background",false);
        lineWidth=Integer.toString(data.getIntOr("line_width",200));
        startOnSurface=target==null;
    }

    private Button button(String label,int x,int y,int w,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x,y,w,17).build());
    }
    private EditBox field(String title,String value,int x,int y,int w,int limit,Consumer<String> change){
        labels.add(new Label(title,x,y));
        var box=addRenderableWidget(new EditBox(font,x,y+10,w,16,Component.literal(title)));
        box.setMaxLength(Math.max(value.length(),limit));
        box.setValue(value);
        box.setResponder(s->{
            if(settingPosition)return;
            change.accept(s);
            status="";
            refresh();
        });
        return box;
    }
    private void switchTab(boolean look){appearance=look;rebuildWidgets();}
    private boolean isText(){return kind.equals("text_display");}
    private boolean isItem(){return kind.equals("item_display");}

    @Override protected void init(){
        labels.clear();
        positionBox=null;
        side=Math.min(330,width*3/5);
        int x=8,w=side-14,half=(w-3)/2,third=w/3;
        button("Transform",x,6,half,()->switchTab(false)).active=appearance;
        button(isText()?"Text":"Model",x+half+3,6,half,()->switchTab(true)).active=!appearance;
        if(startOnSurface){
            startOnSurface=false;
            surface=aim();
            if(surface==null)status="Aim at a block's top before opening Studio, or enter a position.";
        }
        if(!appearance){
            positionBox=field("Position   X Y Z",position,x,29,w,80,s->{position=s;surface=null;});
            for(int i=0;i<3;i++){
                int n=i;
                field("Scale "+"XYZ".charAt(i),scale[i],x+i*third,60,third-2,14,s->scale[n]=s);
            }
            field("Yaw",yaw,x,91,third-2,14,s->yaw=s);
            field("Pitch",pitch,x+third,91,third-2,14,s->pitch=s);
            field("Roll +",roll,x+2*third,91,third-2,14,s->roll=s)
                .setTooltip(Tooltip.create(Component.literal("Extra rotation in degrees around the model's front axis.")));
            button("Lay flat",x,122,half,()->orient("-90"));
            button("Upright",x+half+3,122,half,()->orient("0"));
            button("Scale all = X",x,143,half,()->{scale[1]=scale[2]=scale[0];rebuildWidgets();});
            button("Turn +15",x+half+3,143,half,()->{
                try{yaw=SceneTarget.decimal((Prop.number(yaw,-360,360,"Yaw")+15)%360);rebuildWidgets();}
                catch(IllegalArgumentException ex){status=ex.getMessage();}
            });
            if(isText())facingButton(x,164,w);
            else button(surface==null?"Snap to aimed surface":"Release surface snap",x,164,w,()->{
                if(surface!=null){surface=null;status="Position unlocked.";}
                else{
                    surface=aim();
                    if(surface!=null)billboard="fixed";
                    status=surface==null?"Aim at a block's top before pressing K.":"Snapped to the crosshair point.";
                }
                rebuildWidgets();
            });
        }else if(isText()){
            field("Text  (\\n for a line break)",content,x,31,w,4096,s->content=s);
            button("Color: "+(color.isEmpty()?"Original":color),x,63,w,()->ColorPicker.open(this,"Hologram text",color,"",s->color=s));
            button(shadow?"Shadow on":"Shadow off",x,84,half,()->{shadow=!shadow;rebuildWidgets();});
            button(transparent?"Clear BG":"Background",x+half+3,84,half,()->{transparent=!transparent;rebuildWidgets();});
            field("Wrap width (pixels)",lineWidth,x,106,w,6,s->lineWidth=s);
            facingButton(x,139,w);
            labels.add(new Label("New wording uses one style.",x,165));
        }else{
            int row=32;
            if(isItem()){
                button("Choose from catalog",x,row,w,()->minecraft.gui.setScreen(new StudioScreen(this,this::useItem)));
                row+=22;
            }
            button(isItem()?"Use held item":"Use held block",x,row,w,this::useHeld);
            button("Restore original model",x,row+22,w,()->{replacement=null;rebuildWidgets();});
            facingButton(x,row+44,w);
        }
        int thirdBar=(width-12)/3;
        button("Cancel",6,height-23,thirdBar-2,this::onClose);
        if(target==null)button("Copy place",6+thirdBar,height-23,thirdBar-2,this::copyPlace);
        else button("Reset view",6+thirdBar,height-23,thirdBar-2,()->{orbit=18;viewPitch=-30;});
        button(target==null?"Place prop":"Apply changes",6+thirdBar*2,height-23,thirdBar,this::submit);
        refresh();
    }

    private void facingButton(int x,int y,int w){
        button("Facing: "+billboard+" v",x,y,w,()->DropMenu.open(this,x,y,w,BILLBOARDS,Arrays.asList(BILLBOARDS).indexOf(billboard),i->{
            billboard=BILLBOARDS[i];
            if(!billboard.equals("fixed"))surface=null;
        }));
    }
    private Vec3 aim(){
        if(minecraft.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK
                && hit.getDirection()==Direction.UP)return hit.getLocation();
        return null;
    }
    private void orient(String degrees){
        pitch=degrees;roll="0";clearRotation=true;billboard="fixed";
        if(!isText() && target==null && surface==null && position.equals(initialPosition))surface=aim();
        viewPitch=degrees.equals("-90")?-48:-22;
        rebuildWidgets();
    }
    private void useHeld(){
        var held=minecraft.player.getMainHandItem();
        if(held.isEmpty()){status="Hold a prop in your main hand first.";return;}
        if(isItem())useItem(held);
        else if(held.getItem() instanceof BlockItem block)replacement=NbtUtils.writeBlockState(block.getBlock().defaultBlockState());
        else{status="Hold a block in your main hand.";return;}
        rebuildWidgets();
    }
    private void useItem(ItemStack item){
        replacement=(CompoundTag)ItemStack.CODEC.encodeStart(minecraft.level.registryAccess()
            .createSerializationContext(NbtOps.INSTANCE),item.copyWithCount(1)).getOrThrow();
    }
    private static ListTag floats(float... values){
        var result=new ListTag();
        for(float v:values)result.add(FloatTag.valueOf(v));
        return result;
    }

    private static void recolor(CompoundTag text,String color){
        text.putString("color",color);
        for(var child:text.getListOrEmpty("extra"))if(child instanceof CompoundTag part)recolor(part,color);
    }
    private CompoundTag draft(){
        var data=new CompoundTag();
        for(String key:List.of("item","item_display","text","shadow","see_through","alignment","background",
            "default_background","line_width","text_opacity","block_state","brightness","Tags")){
            if(original.contains(key))data.put(key,original.get(key).copy());
        }
        if(replacement!=null)data.put(isItem()?"item":"block_state",replacement.copy());
        data.putString("billboard",billboard);
        data.put("Rotation",floats(Prop.number(yaw,-360,360,"Yaw"),Prop.number(pitch,-180,180,"Pitch")));
        var transform=original.getCompoundOrEmpty("transformation").copy();
        float[] factors=new float[3];
        for(int i=0;i<3;i++)factors[i]=Prop.number(scale[i],-1024,1024,"Scale");
        transform.put("scale",floats(factors));
        float angle=Prop.number(roll,-360,360,"Roll");
        if(clearRotation){
            transform.put("left_rotation",floats(0,0,0,1));
            transform.put("right_rotation",floats(0,0,0,1));
        }
        if(angle!=0){
            var q=transform.getListOrEmpty("left_rotation");
            var rot=new Quaternionf(q.getFloatOr(0,0),q.getFloatOr(1,0),q.getFloatOr(2,0),q.getFloatOr(3,1));
            rot.rotateLocalZ((float)Math.toRadians(angle));
            transform.put("left_rotation",floats(rot.x,rot.y,rot.z,rot.w));
        }
        data.put("transformation",transform);
        if(isText()){
            if(!content.equals(initialText) || !color.isEmpty()){
                var text=original.getCompoundOrEmpty("text").copy();
                if(!content.equals(initialText)){
                    for(String key:List.of("extra","translate","fallback","with","score","selector","keybind","nbt","type","source","interpret","separator","block","entity","storage"))
                        text.remove(key);
                    text.putString("text",content.replace("\\n","\n"));
                }else if(text.isEmpty()){
                    text.putString("text",content.replace("\\n","\n"));
                }
                if(!color.isEmpty())recolor(text,color);
                data.put("text",text);
            }
            data.putBoolean("shadow",shadow);
            if(transparent){
                data.putInt("background",0);
                data.putBoolean("default_background",false);
            }else if(original.getIntOr("background",0)==0 && !original.getBooleanOr("default_background",false)){
                data.putInt("background",0x40000000);
            }
            if(!lineWidth.matches("[0-9]+"))throw new IllegalArgumentException("Wrap width needs a whole number.");
            data.putInt("line_width",(int)Prop.number(lineWidth,1,100000,"Wrap width"));
        }
        return data;
    }

    private void refresh(){
        error="";
        preview=null;
        try{
            var data=draft();
            Display display=switch(kind){
                case "item_display"->new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY,minecraft.level);
                case "block_display"->new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY,minecraft.level);
                default->new Display.TextDisplay(EntityTypes.TEXT_DISPLAY,minecraft.level);
            };
            display.setId(1);
            display.load(TagValueInput.create(ProblemReporter.DISCARDING,minecraft.level.registryAccess(),data));
            display.tick();
            geometry=DisplayGeometry.measure(minecraft,display);
            if(surface!=null){
                position=geometry.onSurface(surface);
                if(positionBox!=null && !positionBox.getValue().equals(position)){
                    settingPosition=true;
                    try{positionBox.setValue(position);}finally{settingPosition=false;}
                }
            }
            preview=display;
        }catch(Exception ex){error=Objects.toString(ex.getMessage(),"Invalid display settings.");}
    }
    private void copyPlace(){
        if(preview==null)return;
        try{
            minecraft.keyboardHandler.setClipboard("/summon item_display "+Prop.position(position)+" "+draft());
            status="Copied. Paste long commands into a command block.";
        }catch(IllegalArgumentException ex){status=ex.getMessage();}
    }
    private void submit(){
        if(preview==null || minecraft.player==null || minecraft.getConnection()==null)return;
        try{
            long now=System.nanoTime();
            if(now-lastSubmit<800_000_000L)return;
            var data=draft();
            String pos=Prop.position(position);
            if(target==null){
                String command="summon item_display "+pos+" "+data;
                if(minecraft.getConnection().getCommands().getRoot().getChild("summon")==null)
                    throw new IllegalArgumentException("Surface placement requires summon permission.");
                if(command.length()<=256)StudioTransport.send(minecraft,List.of(command));
                else StudioTransport.stage(minecraft,kind,pos,data,minecraft.player.getInventory().getFreeSlot(),List.of());
                status="Placement sent. Open Scene to adjust it.";
            }else{
                data.remove("Tags");
                for(String key:List.copyOf(data.keySet()))
                    if(data.get(key).equals(original.get(key)))data.remove(key);
                if(!pos.equals(initialPosition))data.put("Pos",SceneTarget.coordinates(pos,minecraft));
                target.save(minecraft,this,(SceneScreen)parent,data,List.of(),s->status=s);
                status="Checking selection...";
            }
            lastSubmit=now;
        }catch(Exception ex){status=Objects.toString(ex.getMessage(),"Could not update the prop.");}
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        for(var label:labels)g.text(font,label.text,label.x,label.y,0xffc3c9d4);
        int right=width-7,mid=(side+right)/2,bottom=height-49;
        g.fill(side,6,right,bottom,0xff141820);
        String title=target==null?"New item":kind.replace("_display","")+"  |  Edit";
        if(preview instanceof Display.ItemDisplay item && item.itemRenderState()!=null)
            title=item.itemRenderState().itemStack().getHoverName().getString();
        if(preview instanceof Display.BlockDisplay block && block.blockRenderState()!=null)
            title=block.blockRenderState().blockState().getBlock().getName().getString();
        g.centeredText(font,font.plainSubstrByWidth(title,right-side-6),mid,11,0xfff1cd85);
        if(preview!=null){
            var rotation=new Quaternionf().rotateZ((float)Math.PI).rotateX((float)Math.toRadians(viewPitch)).rotateY((float)Math.toRadians(orbit));
            var state=minecraft.getEntityRenderDispatcher().extractEntity(preview,1);
            float fit=Math.min(right-side-8,bottom-29)*0.90f/geometry.span();
            var offset=rotation.transform(geometry.center()).negate();
            g.entity(state,fit,offset,rotation,null,side,23,right,bottom);
        }
        g.centeredText(font,"Drag to orbit",mid,bottom+4,0xffbac3d0);
        String message=error.isEmpty()?status:error;
        if(message.isEmpty() && surface!=null)message="Snapped to the surface. Type a position to unlock.";
        g.text(font,font.plainSubstrByWidth(message,width-12),6,height-35,error.isEmpty()?0xffebce94:0xffff9c91);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        dragging=e.button()==0 && e.x()>=side && e.y()<height-49;
        return dragging||super.mouseClicked(e,dbl);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(!dragging)return super.mouseDragged(e,dx,dy);
        orbit+=dx*2;
        viewPitch=Math.clamp(viewPitch+(float)dy,-89f,89f);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){dragging=false;return super.mouseReleased(e);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
