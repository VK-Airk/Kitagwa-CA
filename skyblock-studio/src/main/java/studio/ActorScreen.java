package studio;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;

final class ActorScreen extends Screen {
    private static final String[] RANKS={"Default","VIP","VIP+","MVP","MVP+","MVP++","YOUTUBE","Custom"};
    private static final int CUSTOM=RANKS.length-1;
    private String rankColor="gold",plusColor="red",youtubeColor="white",nameColor="gold";
    private StudioPoses.Preset custom,originalPose;
    private int poseGroup;
    private static final String[] POSES={"standing","crouching","sitting","swimming","sleeping","fall_flying"};
    private static final String[] SLOTS={"mainhand","offhand","head","chest","legs","feet"};
    private static final String[] LABELS={"Main hand","Off hand","Helmet","Chest","Legs","Feet"};
    private final ItemStack[] worn=new ItemStack[6];
    private final Screen parent;
    private final SceneTarget target;
    private CompoundTag baseline;
    private String initialPosition;
    private final List<RunnableLabel> labels=new ArrayList<>();
    private record RunnableLabel(String text,int x,int y){}
    private String skin="",name="",prefix="CREATOR",description="",position="~ ~ ~",yaw="0",pitch="0",size="1",message="",error="",texture="",cape="";
    private int tab,rank=5,pose,model,side;
    private boolean showName=true,outer=true,glow=false,gravity=false,invulnerable=true;
    private ClientMannequin preview;
    private double orbit=0;
    private boolean dragging;
    private long lastSpawn;
    ActorScreen(StudioHome parent){
        super(Component.literal("Player summoner"));
        this.parent=parent;
        this.target=null;
        Arrays.fill(worn,ItemStack.EMPTY);
    }

    ActorScreen(SceneScreen parent,SceneTarget target,Mannequin selected){
        super(Component.literal("Edit mannequin"));
        this.parent=parent;
        this.target=target;
        initializedIdentity=true;
        var data=target.original();
        custom=originalPose=StudioPoses.read(selected);
        poseGroup=custom==null?0:custom.group();
        var profile=data.getCompoundOrEmpty("profile");
        skin=profile.getStringOr("name",selected.getProfile().name().orElse(""));
        model=switch(profile.getStringOr("model","")){case "wide"->1;case "slim"->2;default->0;};
        texture=profile.getStringOr("texture","");
        cape=profile.getStringOr("cape","");
        outer=data.getListOrEmpty("hidden_layers").isEmpty();
        gravity=!data.getBooleanOr("NoGravity",false);
        glow=data.getBooleanOr("Glowing",false);
        invulnerable=data.getBooleanOr("Invulnerable",false);
        showName=data.getBooleanOr("CustomNameVisible",false);
        var seat=target.vehicle();
        position=initialPosition=seat==null?SceneTarget.position(data):
            SceneTarget.decimal(seat.getX())+" "+SceneTarget.decimal(seat.getY())+" "+SceneTarget.decimal(seat.getZ());
        var rot=data.getListOrEmpty("Rotation");
        yaw=Float.toString(rot.getFloatOr(0,0)%360);
        pitch=Float.toString(rot.getFloatOr(1,0));
        size=Float.toString((float)selected.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE));
        pose=target.vehicle()!=null?2:index(POSES,data.getStringOr("pose","standing"),0);
        var registry=selected.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var equipment=data.getCompoundOrEmpty("equipment");
        for(int i=0;i<SLOTS.length;i++)worn[i]=equipment.read(SLOTS[i],ItemStack.CODEC,registry).orElse(ItemStack.EMPTY);
        if(!data.getBooleanOr("hide_description",false))
            description=data.read("description",ComponentSerialization.CODEC,registry).map(Component::getString).orElse("");
        String label=data.read("CustomName",ComponentSerialization.CODEC,registry).map(Component::getString).orElse("");
        name=label;
        rank=0;
        int end=label.indexOf("] ");
        if(label.startsWith("[") && end>1){
            prefix=label.substring(1,end);
            rank=index(RANKS,prefix,CUSTOM);
            name=label.substring(end+2);
        }
        if(name.equals(skin))name="";
        var tag=data.getCompoundOrEmpty("CustomName");
        var parts=tag.getListOrEmpty("extra");
        nameColor=tag.getStringOr("color","white");
        if(!parts.isEmpty()){
            rankColor=parts.getCompoundOrEmpty(0).getStringOr("color",nameColor);
            nameColor=parts.getCompoundOrEmpty(parts.size()-1).getStringOr("color",nameColor);
            if(parts.size()>3){
                String accent=parts.getCompoundOrEmpty(1).getStringOr("color",isYouTube()?"white":"red");
                if(isYouTube())youtubeColor=accent;else plusColor=accent;
            }
        }
    }
    private static int index(String[] values,String name,int fallback){
        int result=Arrays.asList(values).indexOf(name);
        return result<0?fallback:result;
    }
    private boolean isYouTube(){return RANKS[rank].equals("YOUTUBE");}
    private void chooseRank(int index){
        rank=index;
        String color=switch(RANKS[rank]){
            case "Default" -> "dark_aqua";
            case "VIP","VIP+" -> "green";
            case "MVP","MVP+" -> "aqua";
            case "YOUTUBE" -> "red";
            default -> "gold";
        };
        rankColor=nameColor=color;
        if(isYouTube())youtubeColor="white";
        else if(rank>0 && rank<CUSTOM)plusColor=RankScreen.Rank.values()[rank-1].accentColor;
    }
    private void button(String label,int x,int y,int w,Runnable run){
        addRenderableWidget(Button.builder(Component.literal(label),b->run.run()).bounds(x,y,w,17).build());
    }
    private void edit(String label,String value,int x,int y,int w,int max,Consumer<String> change){
        labels.add(new RunnableLabel(label,x,y));
        var box=addRenderableWidget(new EditBox(font,x,y+10,w,16,Component.literal(label)));
        box.setMaxLength(Math.max(max,value.length()));box.setValue(value);box.setResponder(s->{change.accept(s);refresh();});
    }
    private void toggle(String label,boolean flag,int x,int y,int w,Runnable run){
        button(label+(flag?" on":" off"),x,y,w,()->{run.run();rebuildWidgets();});
    }
    private void colorButton(String title,String value,String reset,int x,int y,int w,Consumer<String> change){
        button(title+": "+value,x,y,w,()->ColorPicker.open(this,title+" color",value,reset,change,title.equals("Plus") || title.equals("Text")));
    }
    private String poseTitle(){return custom==null?StudioPoses.CLASSIC[pose]:custom.label()+(custom.mirrored()?" (M)":"");}
    private void poseLibrary(int x,int w,int half){
        button("Group: "+StudioPoses.GROUPS[poseGroup]+" v",x,28,w,()->DropMenu.open(this,x,28,w,StudioPoses.GROUPS,poseGroup,n->poseGroup=n));
        var options=StudioPoses.group(poseGroup);
        int count=poseGroup==0?StudioPoses.CLASSIC.length:options.size();
        for(int i=0;i<count;i++){
            int n=i;
            String title=poseGroup==0?StudioPoses.CLASSIC[i]:options.get(i).label();
            boolean chosen=custom==null?poseGroup==0 && i==pose:custom.label().equals(title);
            button((chosen?"> ":"")+title,x+(i%2)*(half+3),49+i/2*19,half,()->{
                if(poseGroup==0){
                    pose=n<POSES.length?n:0;
                    custom=n<POSES.length?null:StudioPoses.DINNERBONE;
                }else{
                    pose=0;custom=options.get(n);
                }
                rebuildWidgets();
            });
        }
        button("Done",x,166,half,()->{tab=2;rebuildWidgets();});
        if(custom!=null && custom.group()!=0)
            button(custom.mirrored()?"Unmirror":"Mirror",x+half+3,166,half,()->{custom=custom.mirror();rebuildWidgets();});
        else button("Next group",x+half+3,166,half,()->{poseGroup=(poseGroup+1)%StudioPoses.GROUPS.length;rebuildWidgets();});
        labels.add(new RunnableLabel(font.plainSubstrByWidth(poseTitle()+"  /  "+(custom==null?"Vanilla":"Studio viewers"),w),x,189));
    }
    @Override protected void init(){
        if(skin.isEmpty() && preview==null && minecraft.player!=null && !initializedIdentity){skin=minecraft.player.getGameProfile().name();initializedIdentity=true;}
        labels.clear();side=Math.min(335,(width*3)/5);int x=8,w=side-14,half=(w-3)/2;
        String[] tabs={"Identity","Outfit","Pose","Skin"};
        for(int i=0;i<tabs.length;i++){int n=i;button(tabs[i],x+i*w/4,6,w/4-1,()->{tab=n;rebuildWidgets();});}
        if(tab==0){
            edit("Skin username",skin,x,31,half,16,s->skin=s);
            edit("Nametag",name,x+half+3,31,half,40,s->name=s);
            button("Rank: "+RANKS[rank]+" v",x,63,half,()->DropMenu.open(this,x,63,half,RANKS,rank,this::chooseRank));
            toggle("Nametag",showName,x+half+3,63,half,()->showName=!showName);
            String standard=switch(RANKS[rank]){
                case "YOUTUBE"->"red";case "VIP","VIP+"->"green";
                case "MVP","MVP+"->"aqua";case "Default"->"dark_aqua";default->"gold";
            };
            boolean hasAccent=isYouTube() || RANKS[rank].contains("+");
            if(rank!=0)colorButton(isYouTube()?"Brackets":"Rank",rankColor,standard,x,84,hasAccent?half:w,s->rankColor=s);
            if(isYouTube())colorButton("Text",youtubeColor,"white",x+half+3,84,half,s->youtubeColor=s);
            else if(RANKS[rank].contains("+"))colorButton("Plus",plusColor,RANKS[rank].equals("VIP+")?"gold":"red",x+half+3,84,half,s->plusColor=s);
            colorButton("Name",nameColor,standard,x,105,w,s->nameColor=s);
            if(rank==CUSTOM)edit("Custom rank prefix",prefix,x,126,w,32,s->prefix=s);
            edit("Description (optional)",description,x,rank==CUSTOM?158:127,w,64,s->description=s);
        } else if(tab==1){
            for(int i=0;i<SLOTS.length;i++){
                int n=i,y=31+i*20;
                String item=worn[i].isEmpty()?"empty":worn[i].getHoverName().getString();
                button(font.plainSubstrByWidth(LABELS[i]+": "+item,w-39),x,y,w-32,()->minecraft.gui.setScreen(new StudioScreen(this,stack->worn[n]=stack)));
                button("×",x+w-29,y,29,()->{worn[n]=ItemStack.EMPTY;rebuildWidgets();});
            }
            button("Copy my equipment",x,154,w,()->{
                var slots=net.minecraft.world.entity.EquipmentSlot.values();
                for(var slot:slots)for(int i=0;i<SLOTS.length;i++)if(SLOTS[i].equals(slot.getName()))worn[i]=minecraft.player.getItemBySlot(slot).copy();
                rebuildWidgets();
            });
        } else if(tab==2){
            button("Poses: "+poseTitle()+" v",x,31,w,()->{poseGroup=custom==null?0:custom.group();tab=4;rebuildWidgets();});
            edit(target==null?"Spawn coordinates":"Position",position,x,53,half,65,s->position=s);
            button("Target block",x+half+3,63,half,()->{
                if(!(minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) || hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK){
                    message="Aim at a block before opening Studio.";return;
                }
                var block=hit.getBlockPos();position=(block.getX()+0.5)+" "+(block.getY()+1)+" "+(block.getZ()+0.5);rebuildWidgets();
            });
            edit("Yaw",yaw,x,84,half,9,s->yaw=s);edit("Pitch",pitch,x+half+3,84,half,9,s->pitch=s);
            edit("Scale (0.1–8)",size,x,115,half,8,s->size=s);
            button("Use my facing",x+half+3,125,half,()->{yaw=String.valueOf(Math.round(minecraft.player.getYRot())%360);pitch=String.valueOf(Math.round(minecraft.player.getXRot()));rebuildWidgets();});
            toggle("Gravity",gravity,x,147,half,()->gravity=!gravity);
            toggle("Glow",glow,x+half+3,147,half,()->glow=!glow);
            toggle("Invulnerable",invulnerable,x,168,w,()->invulnerable=!invulnerable);
        } else if(tab==4){
            poseLibrary(x,w,half);
        } else {
            String[] models={"From skin","Wide","Slim"};
            button("Arms: "+models[model]+" v",x,31,w,()->DropMenu.open(this,x,31,w,models,model,i->model=i));
            toggle("Outer layers",outer,x,53,w,()->outer=!outer);
            edit("Skin texture asset ID (optional)",texture,x,79,w,150,s->texture=s);
            edit("Cape texture asset ID (optional)",cape,x,110,w,150,s->cape=s);
        }
        int third=(width-13)/3;
        button("Back",6,height-23,third-2,this::onClose);
        if(target==null){
            button("Copy summon",6+third,height-23,third-2,()->spawn(true));
            button("Spawn player",6+2*third,height-23,third,()->spawn(false));
        }else button("Apply changes",6+third,height-23,2*third,this::applyChanges);
        refresh();
    }
    private boolean initializedIdentity;
    private static CompoundTag text(String value,String color){
        var t=new CompoundTag();t.putString("text",value);t.putString("color",color);return t;
    }
    private String displayedName(){return name.isBlank()?skin:name;}
    private CompoundTag nametag(){
        var root=text("",nameColor);var parts=new ListTag();
        if(rank>0){
            String tag=rank==CUSTOM?prefix:RANKS[rank];
            int split=rank==CUSTOM?-1:isYouTube()?0:tag.indexOf('+');
            parts.add(text("["+(split<0?tag:tag.substring(0,split)),rankColor));
            if(split>=0)parts.add(text(tag.substring(split),isYouTube()?youtubeColor:plusColor));
            parts.add(text("] ",rankColor));
        }
        parts.add(text(displayedName(),nameColor));root.put("extra",parts);return root;
    }
    private static CompoundTag seat(String tag){
        var t=new CompoundTag();var tags=new ListTag();tags.add(StringTag.valueOf("sbs.seat"));tags.add(StringTag.valueOf(tag));t.put("Tags",tags);
        for(String key:List.of("Invisible","Marker","NoGravity","Invulnerable"))t.putBoolean(key,true);
        return t;
    }
    private CompoundTag actor(String key) throws Exception {
        boolean unnamedProfile=target!=null && skin.isBlank() && !target.original().getCompoundOrEmpty("profile").contains("name");
        if(!unnamedProfile && !skin.matches("[A-Za-z0-9_]{1,16}"))throw new IllegalArgumentException("Enter a Minecraft skin username.");
        float y=Prop.number(yaw,-360,360,"Yaw"),p=Prop.number(pitch,-90,90,"Pitch"),scale=Prop.number(size,target==null?0.1f:0.0625f,target==null?8:16,"Scale");
        var t=TagParser.parseCompoundFully("{Tags:[\"sbs.actor\",\""+key+"\"],Rotation:["+y+"f,"+p+"f],attributes:[{id:\"minecraft:scale\",base:"+scale+"d}]}");
        var profile=new CompoundTag();
        if(target!=null && skin.equals(target.original().getCompoundOrEmpty("profile").getStringOr("name",""))){
            profile=target.original().getCompoundOrEmpty("profile").copy();
            for(String keyToClear:List.of("texture","cape","model"))profile.remove(keyToClear);
        }else if(!skin.isBlank())profile.putString("name",skin);
        if(model!=0)profile.putString("model",model==1?"wide":"slim");
        for(var entry:Map.of("texture",texture,"cape",cape).entrySet()) if(!entry.getValue().isBlank()) {
            var id=net.minecraft.resources.Identifier.tryParse(entry.getValue());
            if(id==null)throw new IllegalArgumentException("Enter a resource-pack texture asset ID.");profile.putString(entry.getKey(),id.toString());
        }
        t.put("profile",profile);
        if(!outer)t.put("hidden_layers",TagParser.parseCompoundFully("{x:[\"cape\",\"jacket\",\"left_sleeve\",\"right_sleeve\",\"left_pants_leg\",\"right_pants_leg\",\"hat\"]}").get("x"));
        if(showName)t.put("CustomName",nametag());t.putBoolean("CustomNameVisible",showName);
        t.putBoolean("hide_description",description.isBlank());
        if(!description.isBlank())t.put("description",text(description,"gray"));
        t.putString("pose",pose==2?"standing":POSES[pose]);
        t.putBoolean("NoGravity",!gravity);t.putBoolean("immovable",!gravity);t.putBoolean("Invulnerable",invulnerable);t.putBoolean("Glowing",glow);
        var equipment=new CompoundTag();
        for(int i=0;i<worn.length;i++)if(!worn[i].isEmpty())
            equipment.store(SLOTS[i],ItemStack.CODEC,minecraft.level.registryAccess().createSerializationContext(NbtOps.INSTANCE),worn[i]);
        StudioPoses.store(t,custom);
        t.put("equipment",equipment);return t;
    }
    private void refresh(){
        message="";error="";preview=null;
        try{
            var tag=actor("sbs.preview");
            if(target!=null){
                if(baseline==null)baseline=tag.copy();
                for(String key:List.of("profile","CustomName","hidden_layers","description")){
                    if(Objects.equals(tag.get(key),baseline.get(key)) && target.original().contains(key))
                        tag.put(key,target.original().get(key).copy());
                }
            }
            var actor=new ClientMannequin(minecraft.level,minecraft.playerSkinRenderCache());actor.setId(1);
            actor.load(TagValueInput.create(ProblemReporter.DISCARDING,minecraft.level.registryAccess(),tag));
            if(pose==2)actor.startRiding(new ArmorStand(EntityTypes.ARMOR_STAND,minecraft.level),true,false);
            preview=actor;
        }catch(Exception e){error=Objects.toString(e.getMessage(),"Invalid actor.");}
    }
    private void applyChanges(){
        try{
            long now=System.nanoTime();
            if(now-lastSpawn<800_000_000L)return;
            target.check(minecraft);
            var current=actor("sbs.preview");
            var old=target.original();
            var patch=new CompoundTag();
            var after=new ArrayList<String>();
            String id=target.entity().getStringUUID();
            for(String field:List.of("profile","CustomName","CustomNameVisible","description","hide_description",
                    "hidden_layers","NoGravity","immovable","Glowing","Invulnerable","pose","Rotation")){
                if(!Objects.equals(current.get(field),baseline.get(field)) && current.contains(field))
                    patch.put(field,current.get(field).copy());
            }
            if(baseline.contains("hidden_layers") && !current.contains("hidden_layers"))
                patch.put("hidden_layers",new ListTag());
            if(baseline.contains("CustomName") && !current.contains("CustomName"))
                after.add("data remove entity "+id+" CustomName");
            if(!current.get("equipment").equals(baseline.get("equipment"))){
                var gear=old.getCompoundOrEmpty("equipment").copy();
                var next=current.getCompoundOrEmpty("equipment");
                for(String slot:SLOTS){
                    if(Objects.equals(next.get(slot),baseline.getCompoundOrEmpty("equipment").get(slot)))continue;
                    if(next.contains(slot))gear.put(slot,next.get(slot).copy());
                    else gear.remove(slot);
                }
                patch.put("equipment",gear);
            }
            boolean resized=!current.getListOrEmpty("attributes").getCompoundOrEmpty(0).get("base").equals(
                baseline.getListOrEmpty("attributes").getCompoundOrEmpty(0).get("base"));
            if(resized || custom!=originalPose){
                if(minecraft.getConnection().getCommands().getRoot().getChild("attribute")==null)
                    throw new IllegalArgumentException("Resizing requires attribute permission.");
                StudioPoses.change(after,id,originalPose,custom);
                if(resized)after.add("attribute "+id+" minecraft:scale base set "+SceneTarget.decimal(Double.parseDouble(size)));
            }
            boolean move=!Prop.position(position).equals(initialPosition);
            boolean seated=target.vehicle()!=null;
            if(seated && (move || pose!=2)){
                if(!(target.vehicle() instanceof ArmorStand stand && stand.isMarker() && stand.isInvisible()))
                    throw new IllegalArgumentException("Dismount this external seat before moving or changing pose.");
                String seatGuard="execute as "+id+" on vehicle if entity @s[type=armor_stand,tag=sbs.seat] run ";
                if(pose==2)after.add(seatGuard+"data modify entity @s Pos set value "+SceneTarget.coordinates(position,minecraft));
                else{
                    after.add(seatGuard+"kill @s");
                    after.add("data modify entity "+id+" Pos set value "+SceneTarget.coordinates(position,minecraft));
                }
            }else if(move)patch.put("Pos",SceneTarget.coordinates(position,minecraft));
            if(!seated && pose==2){
                if(minecraft.getConnection().getCommands().getRoot().getChild("ride")==null)
                    throw new IllegalArgumentException("Sitting requires ride permission.");
                String key="s"+UUID.randomUUID().toString().replace("-","").substring(0,20);
                String mount="@e[type=armor_stand,tag="+key+",limit=1]";
                after.add("execute at "+id+" run summon armor_stand ~ ~ ~ "+seat(key));
                after.add("ride "+id+" mount "+mount);
                after.add("execute as "+mount+" unless data entity @s Passengers[0] run kill @s");
            }
            target.save(minecraft,this,(SceneScreen)parent,patch,after,s->message=s);
            lastSpawn=now;
            message="Checking selection...";
        }catch(Exception ex){message=Objects.toString(ex.getMessage(),"Could not apply changes.");}
    }
    private void spawn(boolean copy){
        try{
            String pos=Prop.position(position);
            String key="a"+UUID.randomUUID().toString().replace("-","").substring(0,20);
            var data=actor(key);
            String command="summon mannequin "+pos+" "+data;
            var after=new ArrayList<String>();
            if(pose==2){
                String rider="@e[type=mannequin,tag="+key+",limit=1]",seatTag="s"+key;
                String mount="@e[type=armor_stand,tag="+seatTag+",limit=1]";
                var seat=seat(seatTag);
                if(copy){
                    data.putString("id","minecraft:mannequin");var passengers=new ListTag();passengers.add(data);seat.put("Passengers",passengers);
                    command="summon armor_stand "+pos+" "+seat;
                }else{
                    after.add("execute at "+rider+" run summon armor_stand ~ ~ ~ "+seat);
                    after.add("ride "+rider+" mount "+mount);
                }
            }
            if(copy){minecraft.keyboardHandler.setClipboard("/"+command);message="Copied. Long commands can be pasted into a command block.";return;}
            if(System.nanoTime()-lastSpawn<800_000_000L)return;
            if(minecraft.getConnection().getCommands().getRoot().getChild("summon")==null){
                if(!pos.equals("~ ~ ~"))throw new IllegalArgumentException("Crew players spawn at your feet. Use ~ ~ ~.");
                var ticket=new CompoundTag();ticket.put("sbs_actor",data);ticket.putBoolean("sbs_sit",pose==2);
                StudioTransport.guest(minecraft,ticket,"sbs_actor");lastSpawn=System.nanoTime();
                message="Spawn requested. Requires the 0.3 Crew helper and editor access.";return;
            }
            if(pose==2 && minecraft.getConnection().getCommands().getRoot().getChild("ride")==null)throw new IllegalArgumentException("Sitting requires the ride permission.");
            StudioTransport.stage(minecraft,"mannequin",pos,data,minecraft.player.getInventory().getFreeSlot(),after);
            lastSpawn=System.nanoTime();message="Spawn requested. Check server feedback.";
        }catch(Exception e){message=Objects.toString(e.getMessage(),"Could not spawn player.");}
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void tick(){if(preview!=null)preview.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        for(var l:labels)g.text(font,l.text,l.x,l.y,0xffc3c9d4);
        int right=width-7,bottom=height-48,mid=(side+right)/2;
        g.fill(side,6,right,bottom,0xff181d26);
        if(preview!=null){
            var state=minecraft.getEntityRenderDispatcher().extractEntity(preview,1);
            state.nameTag=null;
            if(state instanceof StudioPoses.State render)render.studio$setPose(custom);
            if(state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState living){
                living.isUpsideDown=custom==StudioPoses.DINNERBONE;
                living.bodyRot=0;living.yRot=0;
            }
            var rotation=new org.joml.Quaternionf().rotateZ((float)Math.PI).rotateY((float)Math.toRadians(orbit+170));
            float fit=Math.min((right-side)*(custom==null?0.47f:0.40f),(bottom-28)*(custom==null?0.43f:0.34f))/Math.max(.1f,preview.getScale());
            g.entity(state,fit,new org.joml.Vector3f(0,preview.getBbHeight()/2,0),rotation,null,side,19,right,bottom);
            if(showName && preview.getCustomName()!=null)g.centeredText(font,preview.getCustomName(),mid,9,0xffffffff);
        }
        g.centeredText(font,"Drag to turn",mid,bottom+3,0xffc3c9d4);
        g.text(font,font.plainSubstrByWidth(error.isEmpty()?message:error,width-12),6,height-34,error.isEmpty()?0xffebce94:0xffff9c91);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        dragging=e.button()==0 && e.x()>=side && e.y()<height-48;
        return dragging||super.mouseClicked(e,dbl);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(dragging){orbit+=dx*2;return true;}return super.mouseDragged(e,dx,dy);}
    @Override public boolean mouseReleased(MouseButtonEvent e){dragging=false;return super.mouseReleased(e);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
