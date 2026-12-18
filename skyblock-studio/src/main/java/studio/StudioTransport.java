package studio;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;

final class StudioTransport {
    // The integrated server can process chat commands before a creative-slot packet
    // sent in the same frame. Give the packet time to land before referencing it.
    private record Pending(net.minecraft.client.player.LocalPlayer owner,
            net.minecraft.client.multiplayer.ClientPacketListener connection, int slot,
            ItemStack ticket, List<String> batch,long due){}
    private static final Deque<Pending> pending=new ArrayDeque<>();
    private static long tick;
    private static void staged(Minecraft mc,int slot,ItemStack ticket,List<String> commands){
        pending.addLast(new Pending(mc.player,mc.getConnection(),slot,ticket.copy(),List.copyOf(commands),tick+3));
    }
    static void tick(Minecraft mc){
        tick++;
        while(!pending.isEmpty() && pending.peekFirst().due()<=tick){
            var p=pending.removeFirst();
            if(mc.player!=p.owner() || mc.getConnection()!=p.connection())continue;
            if(!ItemStack.matches(mc.player.getInventory().getItem(p.slot()),p.ticket())){
                mc.gui.hud.getChat().addClientSystemMessage(net.minecraft.network.chat.Component.literal("Studio slot changed. Check your inventory and retry."));
                continue;
            }
            send(mc,p.batch());
        }
    }
    // Replace whole item stacks and text components. A recursive merge can leave
    // the previous model, profile or equipment slots attached to the new value.
    static void update(Minecraft client,UUID id,CompoundTag patch,List<String> after) {
        var batch=new ArrayList<String>();
        var simple=new CompoundTag();
        var longValues=new CompoundTag();
        for(String key:patch.keySet()){
            var value=patch.get(key);
            if(!(value instanceof CompoundTag) || key.equals("transformation")){
                simple.put(key,value);
                continue;
            }
            String command="data modify entity "+id+" "+key+" set value "+value;
            if(command.length()<=256)batch.add(command);
            else longValues.put(key,value);
        }
        if(!simple.isEmpty()){
            String command="data merge entity "+id+" "+simple;
            if(command.length()<=256)batch.add(command);
            else longValues.put("fields",simple);
        }
        if(longValues.isEmpty()){
            batch.addAll(after);
            send(client,batch);
            return;
        }
        int slot=client.player.getInventory().getFreeSlot();
        if(!client.player.isCreative() || slot<0)
            throw new IllegalArgumentException("This edit needs Creative and one empty inventory slot.");
        if(client.getConnection().getCommands().getRoot().getChild("item")==null)
            throw new IllegalArgumentException("This edit needs item command permission.");
        String ticket="p"+UUID.randomUUID().toString().replace("-","");
        String source="Inventory[{Slot:"+slot+"b}].components.\"minecraft:custom_data\"."+ticket;
        for(String key:longValues.keySet()){
            String operation=key.equals("fields")?"{} merge":key+" set";
            batch.add("data modify entity "+id+" "+operation+" from entity @s "+source+"."+key);
        }
        String slotName=slot<9?"hotbar."+slot:"inventory."+(slot-9);
        batch.add("execute if data entity @s "+source+" run item replace entity @s "+slotName+" with air");
        batch.addAll(after);
        if(batch.stream().anyMatch(s->s.length()>256))throw new IllegalArgumentException("Edit exceeds the command limit.");
        var paper=new ItemStack(Items.PAPER);
        CustomData.update(DataComponents.CUSTOM_DATA,paper,tag->tag.put(ticket,longValues));
        client.gameMode.handleCreativeModeItemAdd(paper,slot<9?36+slot:slot);
        client.player.getInventory().setItem(slot,paper);
        staged(client,slot,paper,batch);
    }
    static void send(Minecraft client,List<String> commands) {
        var connection=Objects.requireNonNull(client.getConnection());
        if(commands.stream().anyMatch(s->s.length()>256)) throw new IllegalArgumentException("Command too long for chat. Use Copy in a command block.");
        for(String command:commands) connection.sendCommand(command);
    }
    static void guest(Minecraft client,CompoundTag payload,String objective){
        if(!client.player.isCreative())throw new IllegalArgumentException("Guest scene tools need Creative mode.");
        int slot=client.player.getInventory().getFreeSlot();
        if(slot<0)throw new IllegalArgumentException("Free one inventory slot first.");
        var ticket=new ItemStack(Items.PAPER);
        ticket.set(DataComponents.CUSTOM_DATA,CustomData.of(payload));
        client.gameMode.handleCreativeModeItemAdd(ticket,slot<9?36+slot:slot);
        client.player.getInventory().setItem(slot,ticket);
        staged(client,slot,ticket,List.of("trigger "+objective+" set "+(slot+1)));
    }
    static void stage(Minecraft client,String target,String position,CompoundTag data,int slot,List<String> after) {
        var commands=client.getConnection().getCommands().getRoot();
        for(String name:List.of("execute","data","item","summon")) if(commands.getChild(name)==null)
            throw new IllegalArgumentException("Placement requires operator commands.");
        if(!client.player.isCreative() || slot<0) throw new IllegalArgumentException("Use Creative mode with one free inventory slot.");
        String ticket="p"+UUID.randomUUID().toString().replace("-","");
        String storage="storage sbs:t "+ticket;
        String source="Inventory[{Slot:"+slot+"b}].components.\"minecraft:custom_data\"."+ticket;
        String slotName=slot<9?"hotbar."+slot:"inventory."+(slot-9);
        var batch=new ArrayList<>(List.of(
            "data modify "+storage+" set from entity @s "+source,
            "execute if data "+storage+" positioned "+position+" summon minecraft:"+target+" run data modify entity @s {} merge from "+storage,
            "data remove "+storage,
            "execute if data entity @s "+source+" run item replace entity @s "+slotName+" with air"
        ));
        batch.addAll(after);
        if(batch.stream().anyMatch(s->s.length()>256)) throw new IllegalArgumentException("Coordinates exceed command limit.");
        var paper=new ItemStack(Items.PAPER);
        CustomData.update(DataComponents.CUSTOM_DATA,paper,tag->tag.put(ticket,data));
        client.gameMode.handleCreativeModeItemAdd(paper,slot<9?36+slot:slot);
        client.player.getInventory().setItem(slot,paper);
        staged(client,slot,paper,batch);
    }
}
