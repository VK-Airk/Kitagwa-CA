package studio;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static net.minecraft.world.entity.EntityTypes.*;

final class AnimalScreen extends Screen {
    static final List<EntityType<? extends Mob>> SPECIES=List.of(
        PIG,COW,CHICKEN,SHEEP,WOLF,CAT,RABBIT,FOX,MOOSHROOM,HORSE,GOAT,LLAMA,
        BEE,PARROT,PANDA,FROG,ARMADILLO,CAMEL,DONKEY,MULE,OCELOT,POLAR_BEAR,SNIFFER,TURTLE);
    private final Screen parent;
    private final SceneTarget target;
    private final RankScreen.Rank[] ranks=RankScreen.Rank.values();
    private RankScreen.Rank rank=RankScreen.Rank.YOUTUBE;
    private int species,leftWidth,top;
    private String name="",position="~ ~ ~",yaw="0",message="";
    private boolean still=true,dinner,initialDinner;
    private String nameColor="";
    private Mob preview;
    private long lastSubmit;

    AnimalScreen(StudioHome parent){
        super(Component.literal("Ranked animal"));
        this.parent=parent;
        this.target=null;
    }

    AnimalScreen(SceneScreen parent,SceneTarget target){
        super(Component.literal("Edit ranked animal"));
        this.parent=parent;
        this.target=target;
        var data=target.original();
        if(!data.getListOrEmpty("Tags").contains(StringTag.valueOf("sbs.animal")))
            throw new IllegalArgumentException("Select an animal spawned by Studio.");
        species=SPECIES.indexOf(target.entity().getType());
        String label=target.entity().getName().getString();
        for(var candidate:ranks){
            String prefix="["+candidate.label()+"] ";
            if(label.startsWith(prefix)){
                rank=candidate;
                name=label.substring(prefix.length());
                break;
            }
        }
        initialDinner=dinner=StudioPoses.read((Mob)target.entity())==StudioPoses.DINNERBONE;
        var siblings=target.entity().getName().getSiblings();
        if(!siblings.isEmpty()){
            var style=siblings.getLast().getStyle();
            if(style.getColor()!=null)nameColor=style.getColor().serialize();
        }
        position=SceneTarget.position(data);
        yaw=Float.toString(data.getListOrEmpty("Rotation").getFloatOr(0,0)%360);
        still=data.getBooleanOr("NoAI",false);
    }

    static boolean isCandidate(Entity entity){
        if(!(entity instanceof Mob) || !SPECIES.contains(entity.getType()) || !entity.hasCustomName() || !entity.isCustomNameVisible())return false;
        String label=entity.getName().getString();
        return label.startsWith("[") && label.contains("] ");
    }

    private EntityType<? extends Mob> type(){return SPECIES.get(species);}
    private Component nametag(){
        String label=name.isBlank()?type().getDescription().getString():name.strip();
        var text=Component.literal(label);
        if(!nameColor.isBlank())text.setStyle(text.getStyle().withColor(net.minecraft.network.chat.TextColor.parseColor(nameColor).getOrThrow()));
        return rank.coloredPrefix().append(text);
    }
    static CompoundTag animalData(Component label,boolean still,float yaw){
        var data=new CompoundTag();
        var tags=new ListTag();
        tags.add(StringTag.valueOf("sbs.animal"));
        data.put("Tags",tags);
        data.store("CustomName",ComponentSerialization.CODEC,label);
        data.putBoolean("CustomNameVisible",true);
        data.putBoolean("PersistenceRequired",true);
        data.putBoolean("NoAI",still);
        data.putBoolean("Silent",still);
        var rotation=new ListTag();
        rotation.add(FloatTag.valueOf(yaw));
        rotation.add(FloatTag.valueOf(0));
        data.put("Rotation",rotation);
        return data;
    }

    private Button button(String label,int x,int y,int width,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x,y,width,18).build());
    }
    private void field(String label,String value,int x,int y,int w,int max,Consumer<String> onChange){
        var box=addRenderableWidget(new EditBox(font,x,y,w,17,Component.literal(label)));
        box.setMaxLength(max);
        box.setValue(value);
        box.setHint(Component.literal(label));
        box.setResponder(s->{onChange.accept(s);message="";});
    }
    private void cycle(int delta){
        species=Math.floorMod(species+delta,SPECIES.size());
        message="";
        rebuildWidgets();
    }
    @Override protected void init(){
        leftWidth=Math.min(300,width*3/5);
        top=Math.max(6,(height-220)/2);
        int x=8,w=leftWidth-15,half=(w-3)/2;
        button("<",x,top+16,23,()->cycle(-1)).active=target==null;
        button(">",x+w-23,top+16,23,()->cycle(1)).active=target==null;
        var speciesNames=SPECIES.stream().map(t->t.getDescription().getString()).toArray(String[]::new);
        button(speciesNames[species]+(target==null?" v":""),x+25,top+16,w-50,()->DropMenu.open(this,x,top+16,w,speciesNames,species,n->species=n)).active=target==null;
        field(type().getDescription().getString(),name,x,top+49,w,40,s->name=s);
        String[] rankNames=java.util.Arrays.stream(ranks).map(RankScreen.Rank::label).toArray(String[]::new);
        button("Rank: "+rank.label()+" v",x,top+71,w,()->DropMenu.open(this,x,top+71,w,rankNames,rank.ordinal(),n->{rank=ranks[n];nameColor="";}));
        button("Name: "+(nameColor.isEmpty()?"Rank color":nameColor),leftWidth,height-82,width-leftWidth-7,()->
            ColorPicker.open(this,"Animal name",nameColor.isEmpty()?rank.color:nameColor,"",s->nameColor=s));
        button("Dinnerbone "+(dinner?"on":"off"),leftWidth,height-62,width-leftWidth-7,()->{dinner=!dinner;rebuildWidgets();});
        field("~ ~ ~",position,x,top+105,w,80,s->position=s);
        field("0",yaw,x,top+138,half,10,s->yaw=s);
        button("Target block",x+half+3,top+137,half,()->{
            if(minecraft.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK){
                var block=hit.getBlockPos();
                position=(block.getX()+0.5)+" "+(block.getY()+1)+" "+(block.getZ()+0.5);
                message="";
                rebuildWidgets();
            }else message="Aim at a block before opening Studio.";
        });
        button(still?"Still and silent":"Normal movement and sound",x,top+160,w,()->{
            still=!still;rebuildWidgets();
        });
        int third=(width-12)/3;
        button("Back",6,height-23,third-2,this::onClose);
        if(target==null)button("Copy summon",6+third,height-23,third-2,()->submit(true));
        button(target==null?"Spawn animal":"Apply changes",6+(target==null?2:1)*third,height-23,
            target==null?third:2*third,()->submit(false));
        if(preview==null || preview.getType()!=type()){
            try{
                preview=type().create(minecraft.level,EntitySpawnReason.COMMAND);
                if(preview!=null){preview.setId(1);preview.setNoAi(true);}
            }catch(RuntimeException ex){unavailable(ex);}
        }
    }

    private void unavailable(RuntimeException ex){
        preview=null;
        org.slf4j.LoggerFactory.getLogger("SkyBlock Studio").warn("Animal preview unavailable for {}",type(),ex);
    }

    private void submit(boolean copy){
        try{
            String pos=Prop.position(position);
            var data=animalData(nametag(),still,Prop.number(yaw,-360,360,"Yaw"));
            if(target==null && dinner)StudioPoses.store(data,StudioPoses.DINNERBONE);
            String id=EntityType.getKey(type()).getPath();
            String command="summon minecraft:"+id+" "+pos+" "+data;
            if(copy){
                minecraft.keyboardHandler.setClipboard("/"+command);
                message="Copied summon command. Paste it into a command block.";
                return;
            }
            long now=System.nanoTime();
            if(now-lastSubmit<750_000_000L)return;
            if(target!=null){
                var old=target.original();
                data.remove("Tags");
                data.remove("PersistenceRequired");
                if(old.getBooleanOr("NoAI",false)==still){data.remove("NoAI");data.remove("Silent");}
                if(old.getListOrEmpty("Rotation").getFloatOr(0,0)%360==Float.parseFloat(yaw))data.remove("Rotation");
                if(!pos.equals(SceneTarget.position(old)))data.put("Pos",SceneTarget.coordinates(pos,minecraft));
                if(nametag().equals(target.entity().getCustomName()))data.remove("CustomName");
                data.remove("CustomNameVisible");
                var after=new java.util.ArrayList<String>();
                if(initialDinner!=dinner && minecraft.getConnection().getCommands().getRoot().getChild("attribute")==null)
                    throw new IllegalArgumentException("Dinnerbone needs attribute permission.");
                StudioPoses.change(after,target.entity().getStringUUID(),initialDinner?StudioPoses.DINNERBONE:null,dinner?StudioPoses.DINNERBONE:null);
                target.save(minecraft,this,(SceneScreen)parent,data,after,s->message=s);
                message="Checking selection...";
            }else{
                if(minecraft.getConnection().getCommands().getRoot().getChild("summon")==null)
                    throw new IllegalArgumentException("Animal spawning needs summon permission.");
                if(command.length()<=256)StudioTransport.send(minecraft,List.of(command));
                else StudioTransport.stage(minecraft,id,pos,data,minecraft.player.getInventory().getFreeSlot(),List.of());
                message="Spawn requested. Open Scene to edit or remove the animal.";
            }
            lastSubmit=now;
        }catch(Exception ex){message=Objects.toString(ex.getMessage(),"Could not submit animal.");}
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        int right=width-7,bottom=height-85;
        g.text(font,"Animal",8,top+3,0xfff1cd85);

        g.text(font,"Nametag",8,top+38,0xffbdc7d2);
        g.text(font,"Position   X Y Z",8,top+94,0xffbdc7d2);
        g.text(font,"Yaw",8,top+127,0xffbdc7d2);
        g.fill(leftWidth,top,right,bottom,0xff141820);
        if(preview!=null)try{
            var state=minecraft.getEntityRenderDispatcher().extractEntity(preview,1);
            if(state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState living)living.isUpsideDown=dinner;
            float fit=Math.min((right-leftWidth-14)/(preview.getBbWidth()*1.55f),(bottom-top-40)/preview.getBbHeight());
            var rotation=new Quaternionf().rotateZ((float)Math.PI).rotateY((float)Math.toRadians(150));
            g.entity(state,fit,new Vector3f(0,preview.getBbHeight()/2,0),rotation,null,leftWidth,top+25,right,bottom);
        }catch(RuntimeException ex){unavailable(ex);}
        if(preview==null)g.centeredText(font,"No preview",(leftWidth+right)/2,(top+bottom)/2,0xffbdc7d2);
        var title=nametag();
        float factor=Math.min(1f,(float)(right-leftWidth-6)/Math.max(1,font.width(title)));
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate((leftWidth+right)/2f,top+9);
        pose.scale(factor,factor);
        g.centeredText(font,title,0,0,0xffffffff);
        pose.popMatrix();
        g.text(font,font.plainSubstrByWidth(message,width-14),7,height-36,0xffefce93);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
