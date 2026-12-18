package studio;

import com.google.gson.JsonObject;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.*;

final class PackLooks {
    static List<Looks.Look> load(ResourceManager resources,String namespace,String title) {
        Map<String, Looks.Look> byModel=new HashMap<>(), byId=new HashMap<>();
        for(var look:Looks.ALL) {
            var model=look.components().get("minecraft:item_model");
            if(model!=null) byModel.putIfAbsent(model.getAsString(),look);
            byId.putIfAbsent(look.id(),look);
        }
        var list=new ArrayList<Looks.Look>();
        for(var key:resources.listResources("items",id->id.getNamespace().equals(namespace) && id.getPath().endsWith(".json")).keySet()) {
            String path=key.getPath().substring(6,key.getPath().length()-5);
            String shortId=path.substring(path.lastIndexOf('/')+1).toUpperCase(Locale.ROOT);
            var original=byModel.getOrDefault("hypixel_skyblock:"+path,byId.get(shortId));
            String id=original==null?shortId:original.id();
            String name=original==null?Arrays.stream(shortId.toLowerCase(Locale.ROOT).split("_")).map(s->Character.toUpperCase(s.charAt(0))+s.substring(1)).collect(java.util.stream.Collectors.joining(" ")):original.name();
            var components=original==null?new JsonObject():original.components().deepCopy();
            var custom=new JsonObject();
            custom.addProperty("catharsis:disabled",true);
            components.add("minecraft:custom_data",custom);
            components.addProperty("minecraft:item_model",namespace+":"+path);
            if(!components.has("minecraft:custom_name")){
                var label=new JsonObject();label.addProperty("text",name);label.addProperty("italic",false);components.add("minecraft:custom_name",label);
            }
            list.add(new Looks.Look(id,name,original==null?"minecraft:paper":original.material(),title,components,(name+" "+id+" "+path).toLowerCase(Locale.ROOT)));
        }
        list.sort(Comparator.comparing(Looks.Look::name));
        return List.copyOf(list);
    }
}
