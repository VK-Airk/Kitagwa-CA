package studio;

import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.Mannequin;

final class SceneScreen extends Screen {
    private final StudioHome parent;
    private List<Entity> entries=List.of();
    private UUID selected;
    private int first,capacity;
    private boolean confirming;
    private long queryStarted;
    private String status="";
    SceneScreen(StudioHome parent){super(Component.literal("Scene"));this.parent=parent;}
    private Button button(String name,int x,int y,int w,Runnable run){
        return addRenderableWidget(Button.builder(Component.literal(name),b->run.run()).bounds(x,y,w,18).build());
    }
    static String kind(Entity e){
        if(e instanceof Mob)return EntityType.getKey(e.getType()).getPath();
        if(e instanceof Display.BlockDisplay)return "block_display";
        return e instanceof Mannequin?"mannequin":e instanceof Display.ItemDisplay?"item_display":"text_display";
    }
    private static String label(Entity e){
        if(e instanceof Display.ItemDisplay d && d.itemRenderState()!=null)return d.itemRenderState().itemStack().getHoverName().getString();
        if(e instanceof Display.TextDisplay d && d.textRenderState()!=null)return d.textRenderState().text().getString().replace('\n',' ');
        if(e instanceof Display.BlockDisplay d && d.blockRenderState()!=null)return d.blockRenderState().blockState().getBlock().getName().getString();
        return e.getDisplayName().getString();
    }
    private Entity current(){return entries.stream().filter(e->e.getUUID().equals(selected)).findFirst().orElse(null);}
    @Override protected void init(){
        var found=new ArrayList<Entity>();
        for(var e:minecraft.level.entitiesForRendering())if((e instanceof Mannequin || e instanceof Display || AnimalScreen.isCandidate(e)) && e.isAlive() && e.distanceToSqr(minecraft.player)<=32*32)found.add(e);
        found.sort(Comparator.comparingDouble(e->e.distanceToSqr(minecraft.player)));entries=List.copyOf(found);
        capacity=Math.max(1,(height-105)/20);first=Math.clamp(first,0,Math.max(0,entries.size()-capacity));
        for(int i=0;i<capacity && first+i<entries.size();i++){
            Entity e=entries.get(first+i);
            String pos=String.format(Locale.ROOT,"%.1f, %.1f, %.1f",e.getX(),e.getY(),e.getZ());
            String row=(e.getUUID().equals(selected)?"> ":"")+pos+"  |  "+kind(e)+"  |  "+label(e);
            button(font.plainSubstrByWidth(row,width-30),7,24+20*i,width-14,()->{
                selected=e.getUUID();queryStarted=0;confirming=false;status="";rebuildWidgets();
            }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(label(e)+" | "+e.getUUID())));
        }
        int y=height-70;
        button("<",7,y,30,()->page(-capacity)).active=first>0;
        button("Refresh",40,y,65,()->{queryStarted=0;confirming=false;rebuildWidgets();});
        button("Place held item",108,y,Math.min(120,width-149),this::placeHeld)
            .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Arrange a copy of the item or block in your main hand.")));
        button(">",width-37,y,30,()->page(capacity)).active=first+capacity<entries.size();
        int third=(width-14)/3;
        button("Back",7,height-23,third-2,this::onClose);
        button("Edit selected",7+third,height-23,third-2,this::edit).active=current()!=null;
        button(confirming?"Confirm delete":"Delete selected",7+2*third,height-23,third,this::remove).active=current()!=null;
    }
    private void page(int n){first+=n;rebuildWidgets();}
    private void placeHeld(){
        var held=minecraft.player.getMainHandItem();
        if(held.isEmpty()){status="Hold a block or item in your main hand first.";return;}
        try{
            var data=net.minecraft.nbt.TagParser.parseCompoundFully("{Tags:[\"sbs.prop\"],item_display:\"fixed\",Rotation:[0f,0f],transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[1f,1f,1f]}}");
            data.store("item",net.minecraft.world.item.ItemStack.CODEC,minecraft.level.registryAccess()
                .createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),held.copyWithCount(1));
            queryStarted=0;
            minecraft.gui.setScreen(new DisplayEditor(this,null,data,"~ ~1 ~"));
        }catch(Exception ex){status=Objects.toString(ex.getMessage(),"Unable to display the held item.");}
    }
    private void edit(){
        var entity=current();
        confirming=false;
        if(entity==null || !entity.isAlive() || entity.distanceToSqr(minecraft.player)>1024){
            status="Selection moved out of range. Refresh the list.";return;
        }
        var connection=minecraft.getConnection();
        if(connection==null || connection.getCommands().getRoot().getChild("data")==null){
            status="Editing requires operator access to entity data.";return;
        }
        status="Reading the selected object...";
        long request=queryStarted=System.nanoTime();
        connection.getDebugQueryHandler().queryEntityTag(entity.getId(),data->{
            if(minecraft.gui.screen()!=this || queryStarted!=request)return;
            queryStarted=0;
            try{
                var target=new SceneTarget(entity,data);
                target.check(minecraft);
                status="";
                if(entity instanceof Mannequin actor)minecraft.gui.setScreen(new ActorScreen(this,target,actor));
                else if(entity instanceof Mob)minecraft.gui.setScreen(new AnimalScreen(this,target));
                else minecraft.gui.setScreen(new DisplayEditor(this,target,data,SceneTarget.position(data)));
            }catch(Exception ex){status=Objects.toString(ex.getMessage(),"Could not read the selection.");}
        });
    }
    void saved(){
        status="Update sent. Check server feedback.";
        minecraft.gui.setScreen(this);
    }
    private void remove(){
        queryStarted=0;
        var e=current();
        if(e==null || !e.isAlive() || e.distanceToSqr(minecraft.player)>1024){status="Selection is gone or out of range.";confirming=false;rebuildWidgets();return;}
        if(!confirming){confirming=true;status="Delete "+label(e)+"?";rebuildWidgets();return;}
        var root=minecraft.getConnection().getCommands().getRoot();
        if(root.getChild("execute")==null || root.getChild("kill")==null){
            if(e instanceof Mob){status="Removing animals requires operator access.";confirming=false;rebuildWidgets();return;}
            try{
                var ticket=new net.minecraft.nbt.CompoundTag();
                ticket.putIntArray("sbs_target",net.minecraft.core.UUIDUtil.uuidToIntArray(selected));
                StudioTransport.guest(minecraft,ticket,"sbs_delete");status="Studio deletion requested. Requires Crew 0.3 and editor access.";
            }catch(IllegalArgumentException ex){status=ex.getMessage();}
            confirming=false;rebuildWidgets();return;
        }
        String guard="execute as "+selected+" if entity @s[type="+kind(e)+(e instanceof Mob?",tag=sbs.animal":"")+",distance=..32] ";
        var cmds=new ArrayList<String>();
        if(e instanceof Mannequin)cmds.add(guard+"on vehicle if entity @s[type=armor_stand,tag=sbs.seat] run kill @s");
        cmds.add(guard+"run kill @s");
        StudioTransport.send(minecraft,cmds);
        confirming=false;selected=null;status="Delete requested.";rebuildWidgets();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void tick(){
        if(queryStarted!=0 && System.nanoTime()-queryStarted>4_000_000_000L){
            queryStarted=0;status="No entity data returned. Check operator access and retry.";
        }
        if(entries.stream().anyMatch(e->!e.isAlive()))rebuildWidgets();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        g.text(font,"Scene  |  Actors and displays within 32 blocks",7,8,0xfff1cd85);
        if(entries.isEmpty())g.text(font,"No nearby actors or holograms.",8,31,0xffc4c9d3);
        g.text(font,font.plainSubstrByWidth(status,width-14),7,height-41,0xffefce93);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(dy!=0)page(dy>0?-1:1);return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
