package studio;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.scores.PlayerTeam;

final class RankScreen extends Screen {
    enum Rank {
        VIP("sbs_vip","VIP","","green","gold"), VIP_PLUS("sbs_vip1","VIP","+","green","gold"),
        MVP("sbs_mvp","MVP","","aqua","red"), MVP_PLUS("sbs_mvp1","MVP","+","aqua","red"),
        MVP_PLUS_PLUS("sbs_mvp2","MVP","++","gold","red"),
        YOUTUBE("sbs_youtube","","YOUTUBE","red","white");
        final String id,base,accent,color,accentColor;
        Rank(String id,String base,String accent,String color,String accentColor){
            this.id=id;this.base=base;this.accent=accent;this.color=color;this.accentColor=accentColor;
        }
        String label(){return base+accent;}
        String teamTitle(){return "Studio "+label();}
        MutableComponent coloredPrefix(){
            return Component.literal("["+base).withStyle(ChatFormatting.valueOf(color.toUpperCase(Locale.ROOT)))
                .append(Component.literal(accent).withStyle(ChatFormatting.valueOf(accentColor.toUpperCase(Locale.ROOT))))
                .append(Component.literal("] ").withStyle(ChatFormatting.valueOf(color.toUpperCase(Locale.ROOT))));
        }
        String prefix(){
            return "{text:\"["+base+"\",color:\""+color+"\",extra:[{text:\""+accent+"\",color:\""+accentColor+"\"},{text:\"] \",color:\""+color+"\"}]}";
        }
    }
    private final StudioHome parent;
    private Rank selected=Rank.MVP_PLUS_PLUS;
    private String player="",status="",confirmedTeam=null;
    private Button apply,remove;
    private long lastAction;
    RankScreen(StudioHome parent){super(Component.literal("Player ranks"));this.parent=parent;}
    private Button button(String title,int x,int y,int w,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(title),b->action.run()).bounds(x,y,w,18).build());
    }
    private List<String> players(){
        return minecraft.getConnection().getOnlinePlayers().stream().map(p->p.getProfile().name())
            .filter(n->n.matches("[A-Za-z0-9_]{1,16}")).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
    private void cyclePlayer(int step){
        var names=players();
        if(!names.isEmpty())player=names.get(Math.floorMod(names.indexOf(player)+step,names.size()));
        reset();
    }
    private void reset(){confirmedTeam=null;status="";rebuildWidgets();}
    private PlayerTeam currentTeam(){return minecraft.level.getScoreboard().getPlayersTeam(player);}
    private boolean studioTeam(PlayerTeam team){
        return team!=null && Arrays.stream(Rank.values()).anyMatch(r->r.id.equals(team.getName()) && r.teamTitle().equals(team.getDisplayName().getString()));
    }
    private String commandRoot(){
        var root=minecraft.getConnection().getCommands().getRoot();
        return root.getChild("minecraft:team")!=null?"minecraft:team":"team";
    }
    private boolean permitted(){return minecraft.getConnection().getCommands().getRoot().getChild(commandRoot())!=null;}
    @Override protected void init(){
        if(player.isEmpty())player=minecraft.player.getGameProfile().name();
        int left=left(),w=panelWidth(),half=w/2;
        button("<",left,34,25,()->cyclePlayer(-1));
        button(">",left+w-25,34,25,()->cyclePlayer(1));
        var ranks=Rank.values();
        int i=0;
        for(var rank:ranks){
            int start=i*(w-14)/ranks.length;
            i++;
            int end=i==ranks.length?w:i*(w-14)/ranks.length;
            button(rank.label(),left+start,79,end-start-2,()->{selected=rank;reset();}).active=rank!=selected;
        }
        apply=button("Apply rank",left,131,half-1,()->apply(false));
        remove=button("Remove rank",left+half+1,131,w-half-1,this::remove);
        button("Copy commands",left,152,half-1,()->apply(true));
        button("Back",left+half+1,152,w-half-1,this::onClose);
        tick();
    }
    private int panelWidth(){return Math.min(360,width-16);}
    private int left(){return (width-panelWidth())/2;}
    private String target(PlayerTeam team){
        String id=team==null?"":StringArgumentType.escapeIfRequired(team.getName());
        return "@a[name="+player+",team="+id+"]";
    }
    private void apply(boolean copy){
        if(minecraft.getConnection().getPlayerInfo(player)==null){status="Select a connected player.";return;}
        var board=minecraft.level.getScoreboard();
        var dest=board.getPlayerTeam(selected.id);
        if(dest!=null && !studioTeam(dest)){status="Team ID "+selected.id+" is in use by another team.";return;}
        var current=currentTeam();
        var root=commandRoot()+" ";
        var commands=new ArrayList<String>();
        if(dest==null)commands.add(root+"add "+selected.id+" \""+selected.teamTitle()+"\"");
        if(dest==null || !dest.getColor().map(c->c.getSerializedName().equals(selected.color)).orElse(false))
            commands.add(root+"modify "+selected.id+" color "+selected.color);
        if(dest==null || !dest.getPlayerPrefix().equals(selected.coloredPrefix()))
            commands.add(root+"modify "+selected.id+" prefix "+selected.prefix());
        if(copy || current!=dest || dest==null)commands.add(root+"join "+selected.id+" "+target(current));
        if(copy){
            String lines="/"+String.join("\n/",commands);
            minecraft.keyboardHandler.setClipboard(lines);
            if(lines.equals(minecraft.keyboardHandler.getClipboard().replace("\r\n","\n"))){
                status="Copied commands for "+player+". Paste one line at a time.";
            }else{
                for(String command:commands)minecraft.player.sendSystemMessage(Component.literal("/"+command)
                    .withStyle(s->s.withClickEvent(new net.minecraft.network.chat.ClickEvent.SuggestCommand("/"+command))));
                status="Commands in your chat. Click a line to put it in the input box.";
            }
            return;
        }
        if(!permitted()||!ready())return;
        if(current!=null && !studioTeam(current) && !current.getName().equals(confirmedTeam)){
            confirmedTeam=current.getName();status="Applying replaces team "+confirmedTeam+" for "+player+".";
            tick();return;
        }
        if(commands.isEmpty()){status=player+" already has "+selected.label()+".";return;}
        StudioTransport.send(minecraft,commands);confirmedTeam=null;lastAction=System.nanoTime();
        status="Rank requested. Check current team above.";
    }
    private boolean ready(){return System.nanoTime()-lastAction>600_000_000L;}
    private void remove(){
        var current=currentTeam();
        if(!permitted() || !studioTeam(current) || !ready())return;
        StudioTransport.send(minecraft,List.of(commandRoot()+" leave "+target(current)));
        lastAction=System.nanoTime();confirmedTeam=null;status="Rank removal requested.";
    }
    @Override public void tick(){
        if(apply==null || minecraft.level==null || minecraft.getConnection()==null)return;
        boolean online=minecraft.getConnection().getPlayerInfo(player)!=null;
        var current=currentTeam();
        if(current==null || !current.getName().equals(confirmedTeam))confirmedTeam=null;
        apply.active=online && permitted();
        apply.setMessage(Component.literal(confirmedTeam==null?"Apply rank":"Confirm move"));
        remove.active=apply.active && studioTeam(current);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){g.fill(0,0,width,height,0xf0191d26);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        int x=left();var current=currentTeam();
        g.text(font,"Real player ranks",x,8,0xfff1cd85);
        g.text(font,"Online player",x,23,0xffbdc7d2);
        g.centeredText(font,player,width/2,39,0xffffffff);
        String team=current==null?"No team":current.getName();
        g.text(font,font.plainSubstrByWidth("Current team: "+team,panelWidth()),x,60,0xffbdc7d2);
        g.centeredText(font,selected.coloredPrefix().append(player),width/2,110,0xffffffff);
        String note=status.isEmpty() && !permitted()?"Applying ranks requires the server team command.":status;
        g.text(font,font.plainSubstrByWidth(note,panelWidth()),x,177,0xffe5cc92);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
