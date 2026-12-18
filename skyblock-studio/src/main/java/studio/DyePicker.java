package studio;

import com.google.gson.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;

final class DyePicker extends Screen {
    private record Dye(String name,List<String> frames) {}
    private static final List<Dye> ALL=load();
    private final StudioScreen parent;
    private final Consumer<String> apply;
    private List<Dye> filtered=ALL;
    private Dye selected=ALL.getFirst();
    private final List<Button> rows=new ArrayList<>();
    private String query="";
    private int first,frame;
    private static List<Dye> load(){
        var dyes=new ArrayList<Dye>();
        try(var input=DyePicker.class.getResourceAsStream("/studio-dyes.json");
            var reader=new InputStreamReader(Objects.requireNonNull(input),StandardCharsets.UTF_8)){
            var data=JsonParser.parseReader(reader).getAsJsonObject();
            for(String type:List.of("static","animated"))for(var entry:data.getAsJsonObject(type).entrySet()){
                var frames=new ArrayList<String>();
                if(entry.getValue().isJsonArray())entry.getValue().getAsJsonArray().forEach(v->frames.add(v.getAsString()));
                else frames.add(entry.getValue().getAsString());
                String[] words=entry.getKey().substring(4).toLowerCase(Locale.ROOT).split("_");
                for(int i=0;i<words.length;i++)words[i]=Character.toUpperCase(words[i].charAt(0))+words[i].substring(1);
                if(!frames.isEmpty())dyes.add(new Dye(String.join(" ",words)+" Dye",List.copyOf(frames)));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        dyes.sort(Comparator.comparing(Dye::name));return List.copyOf(dyes);
    }
    private final String tint;
    DyePicker(StudioScreen parent,String tint,Consumer<String> apply){
        super(Component.literal("Dye colors"));this.parent=parent;this.apply=apply;this.tint=tint;
    }
    private Button button(String name,int x,int y,int w,Runnable callback){
        return addRenderableWidget(Button.builder(Component.literal(name),b->callback.run()).bounds(x,y,w,18).build());
    }
    @Override protected void init(){
        rows.clear();int left=width/2-16,right=width/2+8;
        var search=addRenderableWidget(new EditBox(font,9,23,left,17,Component.literal("Search dyes")));
        search.setHint(Component.literal("Search dyes"));search.setValue(query);
        search.setResponder(s->{query=s;first=0;filtered=ALL.stream().filter(d->d.name.toLowerCase(Locale.ROOT).contains(s.toLowerCase(Locale.ROOT))).toList();updateRows();});
        int count=Math.max(1,(height-77)/19);
        for(int i=0;i<count;i++){
            final int row=i;
            rows.add(button("",25,44+i*19,left-16,()->{selected=filtered.get(first+row);frame=0;}));
        }
        button("<",9,height-24,26,()->page(-count));button(">",left-17,height-24,26,()->page(count));
        button("Back",38,height-24,left-58,this::onClose);
        button("<",right,height-77,26,()->frame=Math.max(0,frame-1));
        button(">",width-35,height-77,26,()->frame=Math.min(selected.frames.size()-1,frame+1));
        button("Use this color",right,height-48,width-right-9,()->{apply.accept(selected.frames.get(frame));onClose();});
        button("Hex / presets",right,height-25,width-right-9,()->ColorPicker.open(parent,"Item tint",tint,"",value->apply.accept(ColorPicker.hex(value))));

        updateRows();
    }
    private void page(int delta){first=Math.clamp(first+delta,0,Math.max(0,filtered.size()-rows.size()));updateRows();}
    private void updateRows(){
        for(int i=0;i<rows.size();i++){
            var b=rows.get(i);b.visible=first+i<filtered.size();
            if(b.visible)b.setMessage(Component.literal(filtered.get(first+i).name));
        }
    }
    private int color(String hex){return 0xff000000|Integer.parseInt(hex.substring(1),16);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xf0191d26);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        int right=width/2+8,mid=(right+width-9)/2;
        g.text(font,"Dye colors",9,8,0xfff1cd85);
        g.centeredText(font,selected.name,mid,26,0xfff1cd85);
        g.fill(right,42,width-9,height-98,color(selected.frames.get(frame)));
        g.centeredText(font,selected.frames.get(frame),mid,height-93,0xffffffff);
        g.centeredText(font,selected.frames.size()==1?"Static":"Frame "+(frame+1)+"/"+selected.frames.size(),mid,height-72,0xffccd2df);
        for(int i=0;i<rows.size() && first+i<filtered.size();i++){
            int top=47+i*19;g.fill(10,top,21,top+11,color(filtered.get(first+i).frames.getFirst()));
        }
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
