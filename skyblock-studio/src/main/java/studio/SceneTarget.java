package studio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.Entity;

/** Edits bind to the exact entity the operator inspected, including on busy sets. */
record SceneTarget(Entity entity, CompoundTag original, Entity vehicle) {
    SceneTarget(Entity entity, CompoundTag data) {
        this(entity,data,entity.getVehicle());
        if(!matches(data))throw new IllegalArgumentException("Selection changed. Refresh and select it again.");
    }

    private boolean matches(CompoundTag data){
        return data!=null && data.read("UUID",UUIDUtil.CODEC).filter(entity.getUUID()::equals).isPresent();
    }

    void check(Minecraft mc){
        if(mc.level==null || mc.player==null || mc.getConnection()==null ||
            mc.level.getEntity(entity.getId())!=entity || !entity.isAlive() ||
            entity.distanceToSqr(mc.player)>1024 || entity.getVehicle()!=vehicle)
            throw new IllegalArgumentException("Selection changed or moved out of range. Reopen Scene.");
        if(mc.getConnection().getCommands().getRoot().getChild("data")==null)
            throw new IllegalArgumentException("Editing requires operator access.");
    }

    static String decimal(double value){
        return BigDecimal.valueOf(value).setScale(6,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    static String position(CompoundTag data){
        var pos=data.getListOrEmpty("Pos");
        if(pos.size()!=3)throw new IllegalArgumentException("Missing entity position.");
        return decimal(pos.getDoubleOr(0,0))+" "+decimal(pos.getDoubleOr(1,0))+" "+decimal(pos.getDoubleOr(2,0));
    }

    static ListTag coordinates(String position, Minecraft mc){
        String[] parts=Prop.position(position).split(" ");
        double[] origin={mc.player.getX(),mc.player.getY(),mc.player.getZ()};
        var result=new ListTag();
        for(int i=0;i<3;i++){
            String part=parts[i];
            boolean relative=part.startsWith("~");
            double n=relative?origin[i]:0;
            if(!part.equals("~"))n+=Double.parseDouble(relative?part.substring(1):part);
            if(Math.abs(n) >= (i==1?20_000_000:30_000_000))throw new IllegalArgumentException("Outside world bounds.");
            result.add(DoubleTag.valueOf(n));
        }
        return result;
    }

    // Query again before writing so another editor's changes to the same field win.
    void save(Minecraft mc, Screen editor, SceneScreen scene, CompoundTag patch,
              List<String> after, Consumer<String> failed){
        check(mc);
        if(patch.isEmpty() && after.isEmpty())throw new IllegalArgumentException("No changes to apply.");
        mc.getConnection().getDebugQueryHandler().queryEntityTag(entity.getId(),fresh->{
            if(mc.gui.screen()!=editor)return;
            try{
                check(mc);
                if(!matches(fresh))throw new IllegalArgumentException("Object unavailable. Reopen Scene.");
                for(String field:patch.keySet()){
                    if(!Objects.equals(fresh.get(field),original.get(field)))
                        throw new IllegalArgumentException(field+" changed on the server. Reopen the editor.");
                }
                StudioTransport.update(mc,entity.getUUID(),patch,after);
                scene.saved();
            }catch(IllegalArgumentException ex){failed.accept(ex.getMessage());}
        });
    }
}
